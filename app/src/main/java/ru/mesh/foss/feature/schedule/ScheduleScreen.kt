@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.mesh.foss.feature.schedule

import ru.mesh.foss.feature.settings.LocalDiaryRefresh
import ru.mesh.foss.core.*
import ru.mesh.foss.data.*
import ru.mesh.foss.ui.*
import ru.mesh.foss.feature.marks.MarkDetailDialog
import ru.mesh.foss.R

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private fun JSONObject.nullableDouble(key: String): Double? =
    if (isNull(key)) null else optDouble(key).takeUnless { it.isNaN() || it.isInfinite() }

@Composable
fun ScheduleScreen(
    store: SessionStore,
    client: MeshClient,
    studentId: String?,
    personId: String? = null,
    initialDate: String? = null,
    onHomeworkClick: (HomeworkTarget) -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("mesh_settings", android.content.Context.MODE_PRIVATE) }
    val compact = prefs.getBoolean(ScheduleOption.COMPACT.key, false)
    val hideExtra = prefs.getBoolean(ScheduleOption.HIDE_EXTRA.key, false)
    val college = store.diary.collegeSchedule(studentId)
    val hideEmpty = prefs.getBoolean(ScheduleOption.HIDE_EMPTY.key, false)
    var loading by remember { mutableStateOf(studentId != null) }
    // Обновление свайпом «потянуть»: список остаётся, крутится индикатор.
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedDate by remember(initialDate) { mutableStateOf(initialDate ?: MeshCore.today()) }
    var schoolLessons by remember(client, studentId, selectedDate) { mutableStateOf<List<JSONObject>>(emptyList()) }
    val clubs = remember(store, client, studentId, hideExtra) {
        if (studentId.isNullOrBlank() || hideExtra) emptyList() else store.localClubs.read(studentId, client.previewMode)
    }
    val personalLessons = remember(clubs, selectedDate) { localClubLessons(clubs, selectedDate) }
    val lessons = remember(schoolLessons, personalLessons) {
        if (personalLessons.isEmpty()) schoolLessons else (schoolLessons + personalLessons).sortedBy { it.optString("begin") }
    }
    var selectedLesson by remember(studentId, selectedDate) { mutableStateOf<JSONObject?>(null) }
    var selectedMarkId by remember { mutableStateOf<String?>(null) }
    val effectivePersonId = personId?.takeIf { it.isNotBlank() } ?: store.personId

    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(client, studentId, selectedDate, hideExtra, reload, LocalDiaryRefresh.current) {
        if (studentId.isNullOrBlank()) {
            loading = false
            refreshing = false
            return@LaunchedEffect
        }
        loading = true
        error = null
        try {
            val arr = withContext(Dispatchers.IO) { client.getSchedule(studentId, selectedDate) }
            schoolLessons = (0 until arr.length()).map { arr.getJSONObject(it) }.filter { visibleScheduleSource(it.optString("source"), hideExtra) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = MeshCore.describeError(e)
        } finally {
            loading = false
            refreshing = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .swipeDays(
                onPrev = { selectedDate = MeshCore.addDays(selectedDate, -1) },
                onNext = { selectedDate = MeshCore.addDays(selectedDate, 1) }
            )
    ) {
        DaySelector(
            date = selectedDate,
            onPrev = { selectedDate = MeshCore.addDays(selectedDate, -1) },
            onNext = { selectedDate = MeshCore.addDays(selectedDate, 1) },
            onDateSelected = { selectedDate = it }
        )
        val week = remember(selectedDate) {
            val weekday = MeshCore.parseIso(selectedDate).get(java.util.Calendar.DAY_OF_WEEK)
            val monday = MeshCore.addDays(selectedDate, -((weekday + 5) % 7))
            (0..6).map { MeshCore.addDays(monday, it) }
        }
        var weekEvents by remember(client, effectivePersonId, week.first()) {
            mutableStateOf<List<ru.mesh.foss.data.model.CalendarSlot>?>(null)
        }
        LaunchedEffect(client, effectivePersonId, week.first(), college, hideEmpty, reload, LocalDiaryRefresh.current) {
            if ((hideEmpty || college) && !effectivePersonId.isNullOrBlank()) {
                try {
                    weekEvents = withContext(Dispatchers.IO) { client.getWeekSchedule(effectivePersonId, week.first(), week.last()) }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { weekEvents = null }
            }
        }
        val availableDays = remember(hideEmpty, hideExtra, weekEvents) {
            if (hideEmpty) weekEvents?.let { schoolDays(it, hideExtra) } else null
        }
        val badges = remember(college, weekEvents) { if (college) collegeWeek(weekEvents.orEmpty()) else emptyMap() }
        val dayBadge = remember(college, schoolLessons) {
            if (!college || schoolLessons.isEmpty()) null else collegeDay(schoolLessons.map {
                CollegePeriodSlot(it.optString("subject"), it.optString("begin"), it.optString("end"),
                    it.optString("source"), it.optBoolean("isCancelled"))
            })
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            week.filter { day -> availableDays?.contains(day) != false || clubs.any { it.occursOn(day) } }.forEach { day ->
                GlassFilterChip(day == selectedDate, { selectedDate = day }, {
                    val label = java.text.SimpleDateFormat("EE d", UiLanguage.locale).format(MeshCore.parseIso(day).time)
                    if (college) CollegeDayLabel(label, day == week.first(), if (day == selectedDate) dayBadge ?: badges[day] else badges[day])
                    else Text(label)
                })
            }
        }
        Spacer(Modifier.height(4.dp))

        when {
            studentId.isNullOrBlank() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ExpressiveLoading()
                        Spacer(Modifier.height(8.dp))
                        Text(Words.LoadingStudentProfile.text)
                    }
                }
            }
            loading && !refreshing && personalLessons.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ExpressiveLoading()
            }
            error != null && personalLessons.isEmpty() -> {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    GlassButton(onClick = { reload++ }) { Text(Words.Retry.text) }
                }
            }
            lessons.none { it.optString("subject").let { s -> s.isNotBlank() && s != "—" } } ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(Words.NoLessons.text)
                }
            else -> PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = { refreshing = true; reload++ },
                modifier = Modifier.weight(1f)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current)
                ) {
                if (error != null) item {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    TextButton({ reload++ }) { Text(Words.Retry.text) }
                }
                if (dayBadge != null && dayBadge.pairs > 0) item {
                    Text(collegeDayDescription(dayBadge), Modifier.padding(vertical = 6.dp),
                        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                items(lessons.filter { it.optString("subject").let { s -> s.isNotBlank() && s != "—" } }) { lesson ->
                    val begin = lesson.optString("begin").takeIf { it.isNotBlank() && it != "null" }
                    val end = lesson.optString("end").takeIf { it.isNotBlank() && it != "null" }
                    val teacher = lesson.optString("teacher")
                    val room = lesson.optString("room")
                    val homework = lesson.optString("homework")

                    GlassCard(
                        modifier = Modifier.fillMaxWidth().padding(vertical = if (compact) 1.dp else 4.dp).clickable { selectedLesson = lesson },
                        tint = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // M3E: время урока — выразительная тональная пилюля.
                            // В Liquid остаётся прозрачная колонка: M3E-пилюля на стекле не нужна.
                            val liquid = LocalDesign.current == Design.LIQUID
                            val timeColor = if (liquid) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                            Surface(
                                modifier = Modifier.width(74.dp),
                                shape = MaterialTheme.shapes.large,
                                color = if (liquid) {
                                    Color.Transparent
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        begin ?: "—",
                                        fontWeight = FontWeight.Bold,
                                        color = timeColor
                                    )
                                    if (end != null) {
                                        Text(
                                            end,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = timeColor.copy(alpha = 0.75f)
                                        )
                                    }
                                }
                            }
                            // Чуть больше воздуха между временем урока и содержанием.
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    lesson.optString("subject").ifBlank { Words.LessonLabel.text },
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val details = listOfNotNull(
                                    Words.LocalClubLabel.text.takeIf { lesson.optString("source") == "LOCAL_CLUB" },
                                    room.takeIf { it.isNotBlank() },
                                    teacher.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (!compact && details.isNotBlank()) {
                                    Text(
                                        details,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!compact && homework.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        Words.Homework(homework),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable {
                                            onHomeworkClick(
                                                HomeworkTarget(
                                                    date = lesson.optString("date").ifBlank { selectedDate },
                                                    subjectId = lesson.optString("subjectId"),
                                                    subjectName = lesson.optString("subject"),
                                                    text = homework
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                            val marks = lesson.optJSONArray("marks")
                            val attendance = lesson.optString("attendance")
                            val attendanceTone = lesson.optString("attendanceTone")
                            if (attendance.isNotBlank() || (marks != null && marks.length() > 0)) {
                                Spacer(Modifier.width(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (attendance.isNotBlank()) {
                                        AttendanceBadge(attendance, attendanceTone)
                                    }
                                    if (marks != null) {
                                        for (i in 0 until marks.length()) {
                                            val m = marks.optJSONObject(i) ?: continue
                                            val v = m.nullableDouble("value")
                                            val mt = m.optString("markText").takeIf { it.isNotBlank() } ?: formatMark(v)
                                            val w = m.nullableDouble("weight") ?: 1.0
                                            Box(
                                                modifier = Modifier.clickable {
                                                    val id = m.optString("id")
                                                    if (id.isNotBlank()) selectedMarkId = id
                                                }
                                            ) {
                                                WeightedGradeBadge(mt, v, w)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    selectedLesson?.let { lesson ->
        LessonSheet(lesson, client, studentId, effectivePersonId, college, onMark = { selectedMarkId = it }, onDismiss = { selectedLesson = null })
    }

    selectedMarkId?.let { id ->
        MarkDetailDialog(
            markId = id,
            personId = effectivePersonId,
            client = client,
            store = store,
            onDismiss = { selectedMarkId = null }
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun LessonSheet(lesson: JSONObject, client: MeshClient, studentId: String?, personId: String?, college: Boolean, onMark: (String) -> Unit, onDismiss: () -> Unit) {
    val id = lesson.optString("lessonId").toLongOrNull()
    var details by remember(lesson) { mutableStateOf<ru.mesh.foss.data.model.LessonDetails?>(null) }
    var error by remember(lesson) { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(client, lesson, attempt) {
        if (id == null || studentId.isNullOrBlank() || personId.isNullOrBlank()) return@LaunchedEffect
        loading = true
        error = null
        try {
            details = withContext(Dispatchers.IO) { client.getLesson(id, studentId, personId, lesson.optString("source", "PLAN")) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = MeshCore.describeError(e)
        } finally {
            loading = false
        }
    }
    var uploading by remember { mutableStateOf(false) }
    val sheet = rememberModalBottomSheetState(confirmValueChange = { !uploading || it != SheetValue.Hidden })
    ModalBottomSheet(onDismissRequest = { if (!uploading) onDismiss() }, sheetState = sheet) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(lesson.optString("subject"), style = MaterialTheme.typography.headlineSmall)
            listOf("room", "teacher", "homework").map { lesson.optString(it) }.filter { it.isNotBlank() }.forEach { Text(it) }
            if (college) collegeBuilding(details?.building, lesson.optString("building"))?.let { CollegeLocation(it) }
            if (loading) ExpressiveLoading()
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { attempt++ }) { Text(Words.Retry.text) }
            }
            val lessonMarks = details?.marks.orEmpty().ifEmpty {
                lesson.optJSONArray("marks")?.let { marks ->
                    (0 until marks.length()).mapNotNull { index ->
                        marks.optJSONObject(index)?.let { mark ->
                            ru.mesh.foss.data.model.LessonGrade(mark.optString("id"), mark.optString("markText"), mark.nullableDouble("weight"))
                        }
                    }
                }.orEmpty()
            }
            if (lessonMarks.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    lessonMarks.forEach { mark ->
                        val text = mark.text.orEmpty()
                        Box(Modifier.clickable(enabled = !mark.id.isNullOrBlank() && !uploading) { mark.id?.let(onMark) }) {
                            WeightedGradeBadge(text, text.removeSuffix("*").removeSuffix(".").toDoubleOrNull(), mark.weight ?: 1.0)
                        }
                    }
                }
            }
            details?.details?.title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            val tasks = details?.homeworks.orEmpty()
            tasks.mapNotNull { it.text }.distinct().filter { it != lesson.optString("homework") }.forEach { Text(it) }
            val materials = details?.details?.materials.orEmpty() + tasks.flatMap { it.materials.orEmpty() }
            materials.mapNotNull { it.title }.distinct().forEach { Text(it) }
            val student = studentId?.toLongOrNull()
            if (details != null && id != null && id > 0 && student != null && student > 0) {
                key(client, student, id) { LessonPhotoUpload(client, student, id, uploading) { uploading = it } }
            }
        }
    }
}

@Composable
private fun AttendanceBadge(text: String, tone: String) {
    val liquid = LocalDesign.current == Design.LIQUID
    val color = when (tone) {
        "red" -> MaterialTheme.colorScheme.error
        "cyan" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (liquid) Color.Transparent else color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            color = color,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall
        )
    }
}
