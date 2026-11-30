package ru.mesh.foss

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.compose
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import ru.mesh.foss.app.MainActivity
import ru.mesh.foss.app.MarkAlertsWorker
import ru.mesh.foss.app.NavTabs
import ru.mesh.foss.core.Words
import ru.mesh.foss.data.AccountRegistry
import ru.mesh.foss.data.SessionStore
import ru.mesh.foss.widget.*
import java.util.UUID
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class LocalAndroidServicesTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val accountId = UUID.randomUUID().toString()
    private val accountScope = AccountRegistry.scopeFor(accountId)
    private val ui = createAndroidComposeRule<MainActivity>()

    // Use a private synthetic session for widgets as well as the activity. Restore only the settings changed by this suite.
    private val isolatedSettings = object : ExternalResource() {
        private val prefs = context.getSharedPreferences("mesh_settings", Context.MODE_PRIVATE)
        private val keys = listOf("active_account_v1", "nav_bottom", "nav_more", "auto_check_releases", "language")
        private lateinit var original: Map<String, *>

        override fun before() {
            original = prefs.all.filterKeys { it in keys }
            check(prefs.edit().putString("active_account_v1", accountId).remove("nav_bottom").remove("nav_more")
                .putBoolean("auto_check_releases", false).putString("language", "ru").commit())
        }

        override fun after() {
            SessionStore(context, accountScope).clear()
            val edit = prefs.edit()
            keys.forEach { key ->
                when (val value = original[key]) {
                    is String -> edit.putString(key, value)
                    is Boolean -> edit.putBoolean(key, value)
                    else -> edit.remove(key)
                }
            }
            check(edit.commit())
        }
    }

    @get:Rule val rules: RuleChain = RuleChain.outerRule(isolatedSettings).around(ui)

    private fun button(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        val clickable = matcher and hasClickAction()
        ui.waitUntil(15_000) { ui.onAllNodes(clickable).fetchSemanticsNodes().isNotEmpty() }
        val nested = clickable and hasAnyAncestor(hasScrollAction())
        if (ui.onAllNodes(nested).fetchSemanticsNodes().isNotEmpty()) ui.onAllNodes(nested).onFirst().performScrollTo()
        return ui.onAllNodes(clickable).onFirst().assertIsDisplayed()
    }

    private fun editTab(key: String, sign: String) {
        // The labels and +/− controls share a visual row, but the row itself has no semantics node.
        val scroll = hasAnyAncestor(hasScrollAction())
        val label = hasText(NavTabs.label(key)) and scroll and !hasClickAction()
        val row = ui.onNode(label).performScrollTo().assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val actions = ui.onAllNodes(hasText(sign) and hasClickAction() and scroll)
        val matching = actions.fetchSemanticsNodes().withIndex().single { (_, node) ->
            val bounds = node.boundsInRoot
            bounds.height > 0 && row.center.y in bounds.top..bounds.bottom
        }
        actions[matching.index].performClick()
    }

    @Test fun changingTheBottomBarSurvivesClosingAndReopeningDemo() {
        fun enter() = button(hasText(Words.PreviewWithoutSignIn.text)).performClick()
        fun exit() = button(hasContentDescription("${Words.Exit.text} · ${Words.PreviewMode.text}")).performClick()
        enter()
        button(hasTestTag("nav-more")).performClick()
        button(hasText(Words.EditTabs.text)).performClick()
        editTab("schedule", "−")
        editTab("services", "+")
        button(hasText(Words.Done.text)).performClick()

        val expected = listOf("dashboard", "homeworks", "marks", "services")
        assertEquals(expected, NavTabs.load(context).bottom)
        assertTrue("schedule" in NavTabs.load(context).more)
        // The editor's Done action returns to the More sheet. Dismiss the sheet via the system back action.
        instrumentation.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        ui.waitForIdle()
        button(hasTestTag("nav-services")).performClick()
        exit()
        button(hasText(Words.BigQrSignInButton.text))
        ui.activityRule.scenario.recreate()
        enter()
        button(hasTestTag("nav-services"))
        ui.onAllNodes(hasTestTag("nav-schedule")).assertCountEquals(0)
        exit()
        button(hasText(Words.BigQrSignInButton.text))
        assertEquals(expected, NavTabs.load(context).bottom)
    }

    @Test fun clearingOneStoredProfileLeavesTheOtherProfilesIdenticalStudentAndDatesIntact() {
        val firstScope = AccountRegistry.scopeFor(UUID.randomUUID().toString())
        val one = SessionStore(context, firstScope)
        val secondScope = AccountRegistry.scopeFor(UUID.randomUUID().toString())
        val two = SessionStore(context, secondScope)
        val day = "2026-10-12"
        fun populate(store: SessionStore, value: String) {
            store.save("synthetic-$value", value, "student", "person", null)
            store.saveMarkHistory("student", listOf(value))
            store.saveMarksRange(day, day, listOf(JSONObject().put("value", value)))
            store.saveName("entry", value)
            store.saveWidgetSnapshot(JSONObject().put("childName", value).toString())
        }
        try {
            populate(one, "one")
            populate(two, "two")
            one.diary.hideDone = true
            two.diary.selectedPeriod = "second-period"
            assertTrue(SessionStore(context, firstScope).diary.hideDone)
            assertFalse(two.diary.hideDone)
            assertNull(one.diary.selectedPeriod)
            assertEquals("one", one.loadMarksRange(day, day)!!.single().getString("value"))
            assertEquals("two", two.loadMarksRange(day, day)!!.single().getString("value"))

            one.clear()
            val cleared = SessionStore(context, firstScope)
            assertNull(cleared.token)
            assertNull(cleared.studentId)
            assertNull(cleared.loadWidgetSnapshot())
            assertNull(cleared.markHistory("student"))
            assertNull(cleared.loadMarksRange(day, day))
            assertTrue(cleared.loadNameCache().isEmpty())
            assertFalse(cleared.diary.hideDone)

            val retained = SessionStore(context, secondScope)
            assertEquals("synthetic-two", retained.token)
            assertEquals("second-period", retained.diary.selectedPeriod)
            assertEquals(listOf("two"), retained.markHistory("student"))
            assertEquals("two", retained.loadWidgetSnapshot()!!.getString("childName"))
            assertEquals("two", retained.loadNameCache()["entry"])
        } finally {
            one.clear()
            two.clear()
        }
    }

    @OptIn(androidx.glance.ExperimentalGlanceApi::class)
    @Test fun registeredWidgetsRenderTheActiveProfilesSnapshotAsAndroidViews() {
        val components = listOf(MeshWidgetReceiver::class.java, ScheduleWidgetReceiver::class.java, HomeworkWidgetReceiver::class.java)
            .map { ComponentName(context, it) }.toSet()
        val providers = AppWidgetManager.getInstance(context).installedProviders.filter { it.provider in components }
        assertEquals(components, providers.map { it.provider }.toSet())
        assertTrue(providers.all { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 && it.minWidth > 0 })

        val store = SessionStore(context, accountScope)
        store.saveWidgetSnapshot(WidgetSnapshot(childName = "Демо", lessons = listOf(
            WidgetLesson(begin = "09:00", end = "09:45", subject = "Физика QA")),
            homeworks = listOf(WidgetHomework("Алгебра QA", "Задание QA"))).toJson().toString())
        fun render(widget: androidx.glance.appwidget.GlanceAppWidget): List<String> {
            val remote = runBlocking { withTimeout(15_000) { widget.compose(context, size = DpSize(320.dp, 220.dp)) } }
            return ui.runOnIdle {
                val root = remote.apply(context, FrameLayout(context))
                buildList {
                    fun visit(view: View) {
                        if (view is TextView) add(view.text.toString())
                        if (view is ViewGroup) for (index in 0 until view.childCount) visit(view.getChildAt(index))
                    }
                    visit(root)
                }
            }
        }
        assertTrue(render(ScheduleWidget()).any { it.contains("Физика QA") })
        assertTrue(render(HomeworkWidget()).any { it.contains("Задание QA") })
        store.clearStudentData()
        assertTrue(render(ScheduleWidget()).none { it.contains("Физика QA") })
    }

    @SdkSuppress(minSdkVersion = 33)
    @Test fun markNotificationUsesAndroidPermissionChannelAndCancellablePeriodicWork() {
        val manager = requireNotNull(context.getSystemService(NotificationManager::class.java))
        val work = WorkManager.getInstance(context)
        val store = SessionStore(context, accountScope)
        fun activeWork() = work.getWorkInfosForUniqueWork("mesh_marks").get(5, TimeUnit.SECONDS).any { !it.state.isFinished }
        val text = "Демо-уведомление QA"
        manager.cancel(3102)
        try {
            if (!MarkAlertsWorker.permitted(context)) {
                MarkAlertsWorker.notify(context, text)
                assertFalse(manager.activeNotifications.any { it.id == 3102 })
                instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
            }
            ui.waitUntil(10_000) { MarkAlertsWorker.permitted(context) }
            MarkAlertsWorker.configure(context, store, true)
            ui.waitUntil(10_000) { activeWork() }
            assertTrue(store.markAlertsEnabled)
            MarkAlertsWorker.notify(context, text)
            ui.waitUntil(10_000) { manager.activeNotifications.any { it.id == 3102 } }
            val notification = manager.activeNotifications.single { it.id == 3102 }.notification
            val channel = requireNotNull(manager.getNotificationChannel(notification.channelId))
            assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
            assertEquals(text, notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
            assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)
            assertNotNull(notification.contentIntent)
            MarkAlertsWorker.configure(context, store, false)
            ui.waitUntil(10_000) { !activeWork() && manager.activeNotifications.none { it.id == 3102 } }
            assertFalse(store.markAlertsEnabled)
        } finally { MarkAlertsWorker.configure(context, store, false) }
    }
}
