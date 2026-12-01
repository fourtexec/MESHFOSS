@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.mesh.foss.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import ru.mesh.foss.R
import ru.mesh.foss.app.NavTabs
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.feature.services.serviceTitles
import ru.mesh.foss.feature.settings.LocalDiaryRefresh
import ru.mesh.foss.ui.*
import ru.mesh.foss.widget.WidgetUpdater
import java.text.SimpleDateFormat
import java.util.Calendar

private data class DiaryRow(
    val title: String, val subtitle: String, val badge: String = "",
    val start: Int? = null, val end: Int? = null, val times: String = "", val room: String = "", val open: () -> Unit
)
private data class DiarySection(val rows: List<DiaryRow>? = null, val error: String? = null)

@Composable
private fun loadSection(client: MeshClient, student: String?, date: String, refresh: Pair<Int, Int>,
                        enabled: Boolean, load: () -> List<DiaryRow>): DiarySection {
    var state by remember(client, student, date, refresh, enabled) { mutableStateOf(DiarySection()) }
    LaunchedEffect(client, student, date, refresh, enabled) {
        if (!enabled || student == null) { state = DiarySection(emptyList()); return@LaunchedEffect }
        state = try { DiarySection(withContext(Dispatchers.IO) { load() }) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { DiarySection(error = MeshCore.describeError(e)) }
    }
    return state
}

@Composable
internal fun DashboardScreen(client: MeshClient, student: String?, studentName: String, className: String,
                            schoolName: String, open: (String) -> Unit,
                            openSchedule: (String) -> Unit, openHomework: (HomeworkTarget) -> Unit,
                            openSubject: (String, String) -> Unit, openService: (String) -> Unit, search: Boolean) {
    var tomorrow by rememberSaveable { mutableStateOf(false) }
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) { now = Calendar.getInstance(); delay(60_000L - System.currentTimeMillis() % 60_000L) }
    }
    val today = MeshCore.today()
    val date = if (tomorrow && !search) MeshCore.addDays(today, 1) else today
    var query by rememberSaveable { mutableStateOf("") }
    var retry by remember { mutableIntStateOf(0) }
    val refresh = retry to LocalDiaryRefresh.current
    val enabled = !search || query.isNotBlank()
    val schedule = loadSection(client, student, date, refresh, enabled) {
        val lessons = client.getSchedule(requireNotNull(student), date)
        (0 until lessons.length()).mapNotNull { lessons.optJSONObject(it) }.map {
            val begin = it.optString("begin").takeUnless { value -> value == "null" }.orEmpty()
            val end = it.optString("end").takeUnless { value -> value == "null" }.orEmpty()
            val times = listOf(begin, end).filter(String::isNotBlank).joinToString("–")
            val room = it.optString("room").takeUnless { value -> value == "null" }.orEmpty()
            DiaryRow(it.optString("subject"), listOf(times, room).filter(String::isNotBlank).joinToString(" · "),
                start = WidgetUpdater.minutesOfDay(begin), end = WidgetUpdater.minutesOfDay(end), times = times, room = room) { openSchedule(date) }
        }.sortedBy { it.start ?: Int.MAX_VALUE }
    }
    val homework = loadSection(client, student, date, refresh, enabled) {
        client.getHomeworks(requireNotNull(student), date, MeshCore.addDays(date, 7))
            .filter { search || !it.optBoolean("isDone") }.sortedBy { it.optString("dueDate") }.map {
                val target = HomeworkTarget(it.optString("dueDate"), it.optString("subjectId"),
                    it.optString("subjectName"), it.optString("description"))
                DiaryRow(target.subjectName, listOf(target.date, target.text).filter(String::isNotBlank)
                    .joinToString(" · ")) { openHomework(target) }
            }
    }
    val marks = loadSection(client, student, today, refresh, enabled) {
        client.getMarks(requireNotNull(student), MeshCore.addDays(today, -7), today)
            .sortedByDescending { it.optString("date") }.map {
                val subject = it.optString("subjectName")
                DiaryRow(subject, listOf(it.optString("date"), it.optString("controlForm"))
                    .filter(String::isNotBlank).joinToString(" · "), badge = it.optString("markText")) {
                    openSubject(it.optString("subjectId"), subject)
                }
            }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp,
        top = 6.dp, bottom = LocalLiquidBottomPadding.current + 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (search) {
            item {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    label = { Text(Words.OlympiadSearch.text) }, singleLine = true,
                    leadingIcon = { Icon(painterResource(R.drawable.ic_nav_search), null) })
            }
            items(NavTabs.ALL.filter { it != "search" && NavTabs.label(it).contains(query.trim(), true) }) { tab ->
                DiaryListRow(tab, DiaryRow(NavTabs.label(tab), "") { open(tab) }, 0, 1)
            }
            items(serviceTitles().filter { query.isNotBlank() && it.second.contains(query.trim(), true) }) { (id, name) ->
                DiaryListRow("services", DiaryRow(name, "") { openService(id) }, 0, 1)
            }
        } else {
            item(key = "welcome") {
                val colors = MaterialTheme.colorScheme
                val ink = if (LocalDesign.current == Design.LIQUID) colors.onSurface else colors.onPrimaryContainer
                GlassCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLargeIncreased, tint = colors.primaryContainer) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        ShapedPainterIcon(R.drawable.ic_diary_school, colors.primary,
                            if (LocalDesign.current == Design.LIQUID) ink else colors.onPrimary, size = 56.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            val greeting = if (studentName.isBlank()) Words.DiaryWelcome.text
                                else String.format(UiLanguage.locale, Words.DiaryGreeting.text, studentName)
                            Text(greeting, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold, color = ink)
                            val description = listOf(className, schoolName).filter(String::isNotBlank).joinToString(" · ")
                            if (description.isNotBlank()) Text(description, style = MaterialTheme.typography.bodyMedium, color = ink)
                        }
                    }
                }
            }
            item(key = "shortcuts") {
                val colors = MaterialTheme.colorScheme
                val lastMark = marks.rows?.firstOrNull { it.badge.isNotBlank() }
                val gradeSummary = lastMark?.let { "${it.badge} · ${it.title}" } ?: Words.BySubject.text
                val grades: @Composable (Modifier) -> Unit = { modifier ->
                    DiaryShortcut(modifier.testTag("dashboard-shortcut-marks"), R.drawable.ic_nav_marks,
                        NavTabs.label("marks"), gradeSummary, colors.secondaryContainer, colors.onSecondaryContainer) { open("marks") }
                }
                val gifts: @Composable (Modifier) -> Unit = { modifier ->
                    DiaryShortcut(modifier.testTag("dashboard-shortcut-gifts"), R.drawable.ic_diary_gift,
                        Words.DiaryGifts.text, Words.GiftStore.text, colors.tertiaryContainer, colors.onTertiaryContainer) { openService("GIFTS") }
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    if (maxWidth < 275.dp || LocalDensity.current.fontScale > 1.4f) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            grades(Modifier.fillMaxWidth())
                            gifts(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            grades(Modifier.weight(1f).fillMaxHeight())
                            gifts(Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
            item {
                val locale = UiLanguage.locale
                val dateLabel = remember(date, locale) { SimpleDateFormat("EEEE, d MMMM", locale)
                    .format(MeshCore.parseIso(date).time).replaceFirstChar { it.titlecase(locale) } }
                Text(dateLabel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ConnectedSelector(
                        options = listOf(false, true),
                        selected = tomorrow,
                        onSelect = { tomorrow = it },
                        label = { if (it) Words.Tomorrow.text else Words.Today.text },
                        modifier = Modifier.weight(1f),
                        itemModifier = { Modifier.testTag(if (it) "dashboard-day-next" else "dashboard-day-prev") }
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { retry++ }) { Icon(painterResource(R.drawable.ic_refresh), Words.Refresh.text) }
                }
            }
            item {
                val minutes = if (tomorrow) -1 else now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                val lessons = schedule.rows.orEmpty()
                val current = lessons.firstOrNull { it.start != null && it.end != null && minutes >= it.start && minutes < it.end }
                val lesson = current ?: lessons.firstOrNull { it.start != null && it.start > minutes }
                val label = when {
                    lesson == null -> Words.ScheduleTab
                    current == null -> Words.WidgetNextLesson
                    else -> Words.WidgetAtLesson
                }
                val title = lesson?.title ?: if (lessons.isEmpty()) Words.NoLessons.text else Words.WidgetLessonsOver.text
                val shape = MaterialTheme.shapes.extraLargeIncreased
                val colors = MaterialTheme.colorScheme
                val liquid = LocalDesign.current == Design.LIQUID
                val ink = colors.onSurface
                GlassCard(Modifier.fillMaxWidth().clip(shape).testTag("dashboard-next-lesson")
                    .clickable(role = Role.Button) { if (schedule.error != null) retry++ else openSchedule(date) },
                    shape = shape, tint = colors.surfaceContainer) {
                    BoxWithConstraints(Modifier.fillMaxWidth().padding(16.dp)) {
                        val flowerSize = if (maxWidth < 300.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.4f) 44.dp else 58.dp
                        Row(Modifier.fillMaxWidth().heightIn(min = 90.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.clip(RoundedCornerShape(50)).background(colors.surface.copy(alpha = 0.45f))
                                    .padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(painterResource(R.drawable.ic_diary_school), null, Modifier.size(15.dp), tint = ink)
                                    Spacer(Modifier.width(5.dp))
                                    Text(label.text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ink)
                                }
                                Spacer(Modifier.height(3.dp))
                                when {
                                    schedule.error != null -> Text(schedule.error + " · " + Words.Retry.text, color = ink)
                                    schedule.rows == null -> LoadingIndicator()
                                    else -> {
                                        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = ink)
                                        if (lesson != null && lesson.times.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(painterResource(R.drawable.ic_diary_schedule), null, Modifier.size(16.dp), tint = ink)
                                                Spacer(Modifier.width(5.dp))
                                                Text(lesson.times, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = ink)
                                            }
                                        }
                                        if (lesson != null && lesson.room.isNotBlank()) Text(lesson.room, style = MaterialTheme.typography.bodySmall, color = ink)
                                    }
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            ShapedPainterIcon(diarySubjectIcon(lesson?.title.orEmpty()), colors.primary,
                                if (liquid) ink else colors.onPrimary, size = flowerSize, polygon = MaterialShapes.Cookie9Sided)
                        }
                    }
                }
            }
        }
        if (enabled) for ((key, state) in listOf("schedule" to schedule, "homeworks" to homework, "marks" to marks)) {
            if (!search && key == "schedule") continue
            val rows = state.rows.orEmpty().filter {
                !search || (it.title + " " + it.subtitle + " " + it.badge).contains(query.trim(), true)
            }.let { if (search) it else it.take(3) }
            if (search && state.rows != null && rows.isEmpty()) continue
            item(key = "header-$key") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(NavTabs.label(key), Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { open(key) }) { Text(Words.AllItems.text) }
                }
                when {
                    state.error != null -> TextButton(onClick = { retry++ }) { Text(state.error + " · " + Words.Retry.text) }
                    state.rows == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    rows.isEmpty() -> Text(Words.NoData.text, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(rows.size) { i -> DiaryListRow(key, rows[i], i, rows.size) }
        }
    }
}

@Composable
private fun DiaryShortcut(modifier: Modifier, icon: Int, label: String, detail: String,
                         container: Color, content: Color, open: () -> Unit) {
    val ink = if (LocalDesign.current == Design.LIQUID) MaterialTheme.colorScheme.onSurface else content
    val shape = MaterialTheme.shapes.extraLarge
    GlassCard(modifier.clip(shape).clickable(role = Role.Button, onClick = open), shape = shape, tint = container) {
        Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(icon), null, Modifier.size(22.dp), tint = ink)
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ink)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = ink, maxLines = 2,
                    overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun DiaryListRow(key: String, row: DiaryRow, index: Int, count: Int) {
    val colors = MaterialTheme.colorScheme
    val first = if (index == 0) 24.dp else 8.dp
    val last = if (index == count - 1) 24.dp else 8.dp
    val shape = RoundedCornerShape(first, first, last, last)
    GlassCard(Modifier.fillMaxWidth().clip(shape).clickable(role = Role.Button, onClick = row.open),
        shape = shape, tint = colors.surfaceContainer) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            val subjectRow = key == "marks" || key == "homeworks" || key == "schedule"
            val icon = if (subjectRow) diarySubjectIcon(row.title) else NavTabs.icon(key)
            val (surface, content) = when (icon) {
                R.drawable.ic_diary_functions, R.drawable.ic_diary_eco, R.drawable.ic_diary_bolt -> colors.tertiaryContainer to colors.onTertiaryContainer
                R.drawable.ic_diary_menu_book, R.drawable.ic_diary_account_balance -> colors.secondaryContainer to colors.onSecondaryContainer
                else -> colors.primaryContainer to colors.onPrimaryContainer
            }
            ShapedPainterIcon(icon, surface, if (LocalDesign.current == Design.LIQUID) colors.onSurfaceVariant else content,
                size = 40.dp, polygon = shapeForSeed(row.title))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(row.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (row.subtitle.isNotBlank()) Text(row.subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            if (row.badge.isNotBlank()) {
                val high = row.badge.startsWith("5")
                Box(Modifier.defaultMinSize(minWidth = 34.dp, minHeight = 34.dp)
                    .clip(RoundedCornerShape(11.dp)).background(if (high) colors.tertiaryContainer else colors.secondaryContainer)
                    .padding(horizontal = 6.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
                    Text(row.badge, color = if (high) colors.onTertiaryContainer else colors.onSecondaryContainer,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            } else Icon(painterResource(R.drawable.ic_diary_chevron_right), null,
                modifier = Modifier.size(18.dp), tint = colors.onSurfaceVariant)
        }
    }
}

private fun diarySubjectIcon(subject: String): Int {
    val name = subject.lowercase(java.util.Locale.ROOT)
    return when {
        "геометр" in name || "черчен" in name || "geometr" in name -> R.drawable.ic_diary_architecture
        "математ" in name || "алгебр" in name || "math" in name || "algebra" in name -> R.drawable.ic_diary_functions
        "биолог" in name || "biolog" in name -> R.drawable.ic_diary_eco
        "физик" in name || "physic" in name -> R.drawable.ic_diary_bolt
        "истори" in name || "общество" in name || "history" in name -> R.drawable.ic_diary_account_balance
        "литератур" in name || "язык" in name || "literat" in name -> R.drawable.ic_diary_menu_book
        else -> R.drawable.ic_diary_school
    }
}
