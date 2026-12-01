package ru.mesh.foss

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import ru.mesh.foss.app.MainActivity
import ru.mesh.foss.core.DateText
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.core.UiLanguage
import ru.mesh.foss.core.Words
import ru.mesh.foss.feature.services.serviceTitles
import ru.mesh.foss.feature.settings.VersionRowTapCount

@RunWith(AndroidJUnit4::class)
class PhoneDemoTest {
    private val ui = createAndroidComposeRule<MainActivity>()
    private val demoSettings = object : ExternalResource() {
        override fun before() {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            check(context.getSharedPreferences("mesh_settings", Context.MODE_PRIVATE).edit()
                .putBoolean("auto_check_releases", false).putString("language", "ru").commit())
        }
    }

    @get:Rule val rules: RuleChain = RuleChain.outerRule(demoSettings).around(ui)
    private var screen = "dashboard"

    @Before fun enterDemo() {
        clickText(Words.PreviewWithoutSignIn.text)
        destination("dashboard")
    }

    private fun exists(matcher: SemanticsMatcher) =
        ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    private fun await(matcher: SemanticsMatcher) {
        try {
            ui.waitUntil(timeoutMillis = 15_000) { exists(matcher) }
        } catch (e: ComposeTimeoutException) {
            throw AssertionError("On $screen, expected ${matcher.description}", e)
        }
    }

    private fun visible(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        await(matcher)
        val nested = matcher and hasAnyAncestor(hasScrollAction())
        if (exists(nested)) ui.onAllNodes(nested).onFirst().performScrollTo()
        return ui.onAllNodes(matcher).onFirst().assertIsDisplayed()
    }

    private fun clickText(title: String) {
        visible(hasText(title) and hasClickAction()).performClick()
    }

    private fun destination(key: String) {
        screen = key
        visible(hasTestTag("screen-$key"))
    }

    private fun open(key: String) {
        val link = when (key) {
            "settings" -> hasContentDescription(Words.SettingsAndProfile.text) and hasClickAction()
            "search" -> hasContentDescription(Words.OlympiadSearch.text) and hasClickAction()
            else -> hasTestTag("nav-$key")
        }
        if (key !in setOf("search", "settings") && !exists(link)) {
            visible(hasTestTag("nav-more")).performClick()
        }
        visible(link).performClick()
        destination(key)
    }

    private fun back() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        ui.waitForIdle()
    }

    private fun tapVersionOnDevice(row: SemanticsNodeInteraction) {
        val centre = row.fetchSemanticsNode().boundsInWindow.center
        val (x, y) = ui.runOnIdle {
            val decor = ui.activity.window.decorView
            val screenOrigin = IntArray(2).also(decor::getLocationOnScreen)
            val windowOrigin = IntArray(2).also(decor::getLocationInWindow)
            (centre.x + screenOrigin[0] - windowOrigin[0]) to (centre.y + screenOrigin[1] - windowOrigin[1])
        }
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        fun deliver(timeDown: Long, action: Int) {
            val event = MotionEvent.obtain(timeDown, SystemClock.uptimeMillis(), action, x, y, 0)
            try {
                event.source = InputDevice.SOURCE_TOUCHSCREEN
                assertTrue("Android did not deliver the touch event", automation.injectInputEvent(event, true))
            } finally {
                event.recycle()
            }
        }
        val tag = hasTestTag("build-version")
        val atStart = SemanticsMatcher.expectValue(VersionRowTapCount, 0)
        ui.onNode(tag and atStart, useUnmergedTree = true).assertExists()
        repeat(7) { index ->
            val down = SystemClock.uptimeMillis()
            deliver(down, MotionEvent.ACTION_DOWN)
            SystemClock.sleep(65)
            deliver(down, MotionEvent.ACTION_UP)
            if (index < 6) {
                val next = index + 1
                val expected = tag and SemanticsMatcher.expectValue(VersionRowTapCount, next)
                try {
                    ui.waitUntil(timeoutMillis = 3_000) {
                        ui.onAllNodes(expected, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
                    }
                } catch (error: ComposeTimeoutException) {
                    val config = ui.onAllNodes(tag, useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.config
                    val actual = if (config != null && VersionRowTapCount in config) config[VersionRowTapCount] else null
                    throw AssertionError("Physical tap #$next at screen ($x, $y), counter=$actual", error)
                }
                SystemClock.sleep(90)
            }
        }
        ui.waitForIdle()
    }

    /** Scroll a lazy body to its data row if it has not yet been composed. */
    private fun data(text: String, substring: Boolean = false) {
        val body = hasTestTag("screen-$screen")
        val item = hasText(text, substring = substring)
        val row = item and hasAnyAncestor(body)
        val list = hasAnyAncestor(body) and SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex) and
            SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        try {
            ui.waitUntil(timeoutMillis = 1_500) { exists(row) }
        } catch (_: ComposeTimeoutException) {
            if (exists(list)) ui.onAllNodes(list).onFirst().performScrollToNode(item)
        }
        visible(row)
    }

    /** The CI phone has networking disabled and this test has opened the synthetic diary. */
    private fun captureDemoScreen(name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureDemoScreens") != "true") return
        val resolver = ui.activity.contentResolver
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MESHFOSS-preview")
        }
        val uri = requireNotNull(resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
        val image = ui.onRoot().captureToImage().asAndroidBitmap()
        requireNotNull(resolver.openOutputStream(uri)).use { output ->
            check(image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output))
        }
    }

    @Test fun diaryShortcutsOpenGradesAndGiftCatalogue() {
        await(hasTestTag("dashboard-shortcut-marks"))
        captureDemoScreen("diary")
        visible(hasTestTag("dashboard-shortcut-marks")).performClick()
        destination("marks")
        data(Words.ByDate.text)
        captureDemoScreen("marks")
        back()
        destination("dashboard")
        visible(hasTestTag("dashboard-shortcut-gifts")).performClick()
        destination("services")
        data(Words.GiftStore.text)
        await(hasText("Звезда"))
        captureDemoScreen("gifts")
    }

    @Test fun dayCardOpensScheduleForTheChosenDay() {
        fun checkDay(control: String, day: Words) {
            visible(hasTestTag("dashboard-day-$control")).performClick()
            visible(hasTestTag("dashboard-next-lesson")).performClick()
            destination("schedule")
            data(day.text)
            data("Алгебра", substring = true)
            back()
            destination("dashboard")
        }
        checkDay("next", Words.Tomorrow)
        checkDay("prev", Words.Today)
    }

    @Test fun marksModesFitTwoRowsAndRespondAtTheirCentres() {
        open("marks")
        val rows = listOf(
            listOf("marks-mode-subject" to Words.BySubject.text, "marks-mode-date" to Words.ByDate.text),
            listOf("marks-mode-points" to Words.ToCorrect.text, "marks-mode-final" to Words.FinalGrades.text)
        )
        ui.assertConnectedControls("marks", rows)
        val originalBounds = rows.flatten().associate { (tag, _) ->
            tag to ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        }
        for ((tag, _) in rows.flatten()) {
            val button = ui.onNodeWithTag(tag)
            button.performTouchInput { click(center) }
            button.assertIsSelected()
            if (tag == "marks-mode-date") {
                await(hasTestTag("marks-dates-list"))
                val list = ui.onNodeWithTag("marks-dates-list")
                val date = MeshCore.addDays(MeshCore.today(), -2)
                list.performScrollToKey("date-$date")
                val day = ui.onNodeWithTag("marks-day-$date").assertIsDisplayed()
                org.junit.Assert.assertEquals("Day scrolled to the top of the date list",
                    list.fetchSemanticsNode().boundsInRoot.top, day.fetchSemanticsNode().boundsInRoot.top, 1f)
            }
            ui.assertConnectedControls("marks", rows)
            for ((control, bounds) in originalBounds) {
                org.junit.Assert.assertEquals("$control moved after selecting $tag", bounds,
                    ui.onNodeWithTag(control).fetchSemanticsNode().boundsInRoot)
            }
        }
    }

    @Test fun dashboardDayButtonsFitSideBySideAfterSelectionChanges() {
        val days = listOf("dashboard-day-prev" to Words.Today.text, "dashboard-day-next" to Words.Tomorrow.text)
        for (tag in listOf(days.last().first, days.first().first, days.last().first)) {
            visible(hasTestTag(tag)).performTouchInput { click(center) }
            ui.onNodeWithTag(tag).assertIsSelected()
            ui.assertConnectedControls("dashboard", listOf(days))
            val screenBounds = ui.onNodeWithTag("screen-dashboard").fetchSemanticsNode().boundsInRoot
            val left = ui.onNodeWithTag(days.first().first).fetchSemanticsNode().boundsInRoot.left
            val right = ui.onNodeWithTag(days.last().first).fetchSemanticsNode().boundsInRoot.right
            org.junit.Assert.assertEquals("Day selector horizontal insets", left - screenBounds.left,
                screenBounds.right - right, 1f)
        }
    }

    @Test fun dashboardOpensTheSpecificAssignmentAndGradedSubject() {
        val homework = "§ 14, № 412–416 письменно"
        data(homework, substring = true)
        visible(hasText(homework, substring = true) and hasClickAction()).performClick()
        destination("homeworks")
        data(Words.Tomorrow.text)
        data(homework, substring = true)
        back()
        destination("dashboard")
        data("Проект", substring = true)
        visible(hasText("Проект", substring = true) and hasClickAction()).performClick()
        destination("marks")
        data("Информатика")
        data(Words.GradeCount.text)
    }

    @Test fun phoneRetainsNavigationAcrossTwoRotations() {
        fun rotate(request: Int, orientation: Int) {
            ui.activityRule.scenario.onActivity { it.requestedOrientation = request }
            ui.waitUntil(timeoutMillis = 15_000) {
                ui.activity.resources.configuration.orientation == orientation
            }
        }
        val width = ui.activity.resources.configuration.screenWidthDp
        assertTrue("Expected a narrow phone, found ${width}dp", width in 320..380)
        open("schedule")
        try {
            rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE)
            destination("schedule")
            open("marks")
        } finally {
            rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT)
        }
        destination("marks")
        data("Алгебра", substring = true)
        back()
        destination("schedule")
        data("Алгебра", substring = true)
    }

    @Test fun bottomTabsShowDiaryDataAndBackRestoresEachDestination() {
        data("Алгебра", substring = true)
        open("schedule")
        data("Алгебра", substring = true)
        open("marks")
        data("Алгебра", substring = true)
        open("homeworks")
        clickText(Words.AllItems.text)
        data("§ 14, № 412–416 письменно", substring = true)
        back()
        destination("marks")
        back()
        destination("schedule")
        data("Алгебра", substring = true)
        back()
        destination("dashboard")
    }

    @Test fun moreScreensReachTheirEndpointOrExplainTheMissingSession() {
        open("attendance")
        clickText(Words.MedicalRecords.text)
        data(Words.Exemption.text, substring = true)
        open("food")
        clickText(Words.Buffet.text)
        data("Яблоко")
        open("portfolio")
        data("Демо-школа", substring = true)
        open("olympiads")
        data("Демо-олимпиада", substring = true)
        open("ranking")
        data("Алгебра", substring = true)
        open("moskvenok")
        data(Words.MoskvenokNoSession.text)
        clickText(Words.Retry.text)
        data(Words.MoskvenokNoSession.text)
        back()
        destination("ranking")
    }

    @Test fun settingsAndSearchNavigateThroughNormalPhoneControls() {
        open("settings")
        data(Words.Language.text)
        clickText(Words.Application.text)
        val build = Words.AppBuild(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
        data(build)
        val versionRow = visible(hasText(build) and hasClickAction())
        val touchBounds = versionRow.fetchSemanticsNode().boundsInRoot
        tapVersionOnDevice(versionRow)
        val panelRoot = hasTestTag("build-artwork")
        fun unmerged(matcher: SemanticsMatcher) =
            ui.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        try {
            ui.waitUntil(timeoutMillis = 10_000) { unmerged(panelRoot) }
        } catch (error: ComposeTimeoutException) {
            val dockHit = ui.onAllNodes(hasClickAction()).fetchSemanticsNodes().any { node ->
                SemanticsProperties.TestTag in node.config && node.config[SemanticsProperties.TestTag].startsWith("nav-") &&
                    node.boundsInRoot.contains(touchBounds.center)
            }
            val rowNodes = ui.onAllNodes(hasTestTag("build-version"), useUnmergedTree = true).fetchSemanticsNodes()
            val count = rowNodes.mapNotNull { node ->
                if (VersionRowTapCount in node.config) node.config[VersionRowTapCount] else null
            }
            val active = InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow
            val androidClose = active?.findAccessibilityNodeInfosByText(Words.Close.text)
                .orEmpty().any { it.text?.toString() == Words.Close.text }
            throw AssertionError("Version row=$touchBounds, dockOverlap=$dockHit, " +
                "settings=${unmerged(hasTestTag("screen-settings"))}, close=${unmerged(hasText(Words.Close.text))}, " +
                "dialog=${unmerged(isDialog())}, mergedPanel=${exists(panelRoot)}, count=$count, " +
                "androidClose=$androidClose, activityWindowFocus=${ui.activity.hasWindowFocus()}", error)
        }
        ui.onNode(panelRoot, useUnmergedTree = true).assertIsDisplayed()
        ui.onNode(hasText(BuildConfig.VERSION_NAME.substringBefore('-')) and hasAnyAncestor(panelRoot),
            useUnmergedTree = true).assertIsDisplayed()
        val change = SemanticsMatcher("colour action") {
            SemanticsActions.OnClick in it.config && it.config[SemanticsActions.OnClick].label == Words.ChangeColors.text
        }
        val panel = ui.onNode(change and hasAnyAncestor(panelRoot), useUnmergedTree = true).assertIsDisplayed()
        fun colours() = panel.captureToImage().toPixelMap().let { pixels ->
            (2..6).flatMap { x -> (2..6).map { y -> pixels[pixels.width * x / 8, pixels.height * y / 8] } }
        }
        val initial = if (android.os.Build.VERSION.SDK_INT >= 28) colours() else null
        panel.performTouchInput { click(center) }
        ui.waitForIdle()
        if (initial != null) assertTrue("The display should respond to a tap", colours() != initial)
        clickText(Words.Close.text)
        ui.onNode(panelRoot, useUnmergedTree = true).assertDoesNotExist()
        data(build)
        data(Words.ExpressiveCredit.text)
        back()
        destination("dashboard")
        open("search")
        val field = hasSetTextAction() and hasAnyAncestor(hasTestTag("screen-search"))
        visible(field).performTextInput(Words.Clubs.text)
        val result = hasText(Words.Clubs.text) and hasAnyAncestor(hasTestTag("screen-search")) and
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        await(result)
        ui.onNode(result).performScrollTo().assertIsDisplayed().performClick()
        destination("services")
        data("Робототехника")
        ui.waitUntil("Переход к кружкам завершён и клавиатура скрыта", timeoutMillis = 10_000) {
            !exists(hasTestTag("screen-search")) &&
            ui.runOnIdle {
                val window = ui.activity.window.decorView
                window.hasWindowFocus() &&
                    ViewCompat.getRootWindowInsets(window)?.isVisible(WindowInsetsCompat.Type.ime()) == false
            }
        }
        visible(hasContentDescription(Words.NavigateBack.text) and hasClickAction()).performClick()
        destination("search")
        visible(field and hasText(Words.Clubs.text))
        ui.onNode(result).assertIsDisplayed()
    }

    @Test fun eachSchoolServiceRendersDemoData() {
        open("services")
        val services = serviceTitles().toMap()
        fun section(name: String) = clickText(services.getValue(name))
        data("4 → 5")
        section("VACATIONS")
        // The name is also on the navigation chip, so assert the date range from the loaded vacation.
        val today = MeshCore.today()
        val date = DateText.formatDate(MeshCore.addDays(today, 14), UiLanguage.locale)
        data("$date – ", substring = true)
        section("HEALTH")
        data(Words.Exemption.text)
        section("EXAMS")
        data("ОГЭ")
        section("PREP")
        clickText("Математика")
        data("Треугольники")
        clickText(Words.Open.text)
        data("Площадь треугольника")
        back()
        data("Треугольники")
        section("GRADEBOOK")
        data("Информатика")
        section("CARD")
        data("DEMO")
        clickText("QR")
        data(Words.OpenLink.text)
        section("SKILLS")
        data("Обсуждаю идеи с командой", substring = true)
        section("CLUBS")
        data("Робототехника")
        clickText(Words.ClubEnrolled.text)
        data("Ср 16:00")
        section("GIFTS")
        data("Звезда")
        clickText(Words.StarTasks.text)
        data("Знакомство с библиотекой")
        clickText(Words.StarReceived.text)
        data("Комета")
        clickText(Words.StarClassmates.text)
        data("Демо-участник")
        clickText(Words.StarRating.text)
        data("Демо-участник", substring = true)
        back()
        destination("dashboard")
    }

    @Test fun giftPurchaseNeedsConfirmationAndAppearsInDemoHistory() {
        open("services")
        clickText(serviceTitles().toMap().getValue("GIFTS"))
        data("★ 90")
        visible(hasContentDescription("${Words.StarViewGift.text} · Звезда")).performClick()
        if (android.os.Build.VERSION.SDK_INT >= 28) visible(hasTestTag("gift-art-animation"))
        clickText(Words.Close.text)
        data("★ 90")
        visible(hasTestTag("gift-buy-demo-star")).assertIsEnabled().performClick()
        clickText(Words.StarSelf.text)
        data("${Words.StarBalance.text}   90 → 80 ★")
        clickText(Words.Cancel.text)
        clickText(Words.StarSelf.text)
        clickText(Words.StarDemoSend.text)
        data("★ 80")
        data("Звезда")
        data("Демо Ученик")
    }

    @Test fun directoryCanRecoverFromAnUnknownDemoCode() {
        open("services")
        clickText(serviceTitles().toMap().getValue("GIFTS"))
        clickText(Words.StarClassmates.text)
        clickText(Words.StarCode.text)
        val field = hasSetTextAction() and hasAnyAncestor(hasTestTag("screen-services"))
        visible(field).performTextInput("MISSING-CODE")
        clickText(Words.OlympiadSearch.text)
        data(Words.Retry.text)
        visible(field).performTextReplacement("DEMO-FRIEND")
        clickText(Words.OlympiadSearch.text)
        data("Демо-участник")
        ui.onNode(hasText(Words.Retry.text)).assertDoesNotExist()
    }
}
