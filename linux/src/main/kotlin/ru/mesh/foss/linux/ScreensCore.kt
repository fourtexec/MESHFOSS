@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package ru.mesh.foss.linux

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.data.MeshClient
import java.util.Locale

@Composable
fun ScheduleScreen(client: MeshClient, store: LinuxSessionStore) {
    var date by remember { mutableStateOf(MeshCore.today()) }
    var lessons by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var selectedLesson by remember { mutableStateOf<JSONObject?>(null) }
    var dayMarks by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }

    LaunchedEffect(date, reload) {
        loading = true
        error = null
        try {
            lessons = withContext(Dispatchers.IO) {
                client.getSchedule(store.studentId, date).objects()
            }
            // Оценки за день: в ответе расписания их обычно нет, берём из marks.
            dayMarks = withContext(Dispatchers.IO) {
                runCatching { client.getMarks(store.studentId, date, date) }
                    .getOrDefault(emptyList())
                    .groupBy { it.str("subjectId") }
                    .mapValues { (_, list) -> list.map { it.optText("markText") } }
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить расписание"
        } finally {
            loading = false
        }
    }

    val lesson = selectedLesson
    if (lesson != null) {
        LessonDetailScreen(
            client = client,
            store = store,
            lesson = lesson,
            onBack = { selectedLesson = null },
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = { date = MeshCore.addDays(date, -1) }) { Text("‹") }
            Text(MeshCore.dateRu(date, weekday = true), style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = { date = MeshCore.addDays(date, 1) }) { Text("›") }
            OutlinedButton(onClick = { date = MeshCore.today() }) { Text("Сегодня") }
        }

        when {
            loading -> LoadingBox("Загружаю расписание…")
            error != null -> ErrorBox(error!!) { reload++ }
            lessons.isEmpty() -> EmptyState("На этот день уроков нет")
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(lessons) { lesson ->
                    LessonCard(lesson, dayMarks[lesson.str("subjectId")].orEmpty()) { selectedLesson = lesson }
                }
            }
        }
    }
}

@Composable
private fun LessonCard(lesson: JSONObject, dayMarks: List<String>, onClick: () -> Unit) {
    Panel(onClick = onClick) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.width(92.dp)) {
                Text(
                    listOf(lesson.str("begin"), lesson.str("end")).filter { it.isNotBlank() }
                        .joinToString("–").ifBlank { "—" },
                    style = MaterialTheme.typography.titleMedium,
                )
                val number = lesson.intOrNull("number")
                if (number != null) {
                    Text("Урок $number", style = MaterialTheme.typography.bodySmall)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(lesson.optText("subject"), style = MaterialTheme.typography.titleMedium)
                val details = listOf(lesson.str("room"), lesson.str("teacher"))
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (details.isNotBlank()) {
                    Text(details, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (lesson.str("homework").isNotBlank()) {
                    Text("ДЗ: ${lesson.str("homework")}", style = MaterialTheme.typography.bodySmall)
                }
                val mark = lesson.num("mark")
                if (mark != null) {
                    Text("Оценка: ${fmt(mark)}", color = MaterialTheme.colorScheme.primary)
                }
                if (dayMarks.isNotEmpty()) {
                    Text(
                        "Оценки: ${dayMarks.joinToString(", ")}",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
fun MarksScreen(client: MeshClient, store: LinuxSessionStore) {
    var tab by remember { mutableStateOf("date") }
    var selectedMark by remember { mutableStateOf<String?>(null) }
    var selectedSubject by remember { mutableStateOf<JSONObject?>(null) }

    val markId = selectedMark
    if (markId != null) {
        MarkDetailScreen(
            client = client,
            personId = store.personId,
            markId = markId,
            onBack = { selectedMark = null },
        )
        return
    }

    val subject = selectedSubject
    if (subject != null) {
        SubjectMarksDetail(subject, onMark = { selectedMark = it }, onBack = { selectedSubject = null })
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Текущие оценки", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Chip("По дате", selected = tab == "date") { tab = "date" }
            Chip("По предмету", selected = tab == "subject") { tab = "subject" }
        }
        when (tab) {
            "date" -> MarksByDateTab(client, store) { selectedMark = it }
            else -> MarksBySubjectTab(
                client,
                store,
                onSubject = { selectedSubject = it },
                onMark = { selectedMark = it },
            )
        }
    }
}

/** Вкладка «По дате»: все оценки текущей четверти, от новых к старым. */
@Composable
private fun MarksByDateTab(client: MeshClient, store: LinuxSessionStore, onMark: (String) -> Unit) {
    val quarter = remember { currentQuarter(MeshCore.today()) }
    var marks by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            marks = withContext(Dispatchers.IO) {
                client.getMarks(store.studentId, quarter.first, quarter.second)
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить оценки"
        } finally {
            loading = false
        }
    }

    val days = remember(marks) {
        marks.groupBy { it.str("date") }.toList().sortedByDescending { it.first }
    }

    when {
        loading -> LoadingBox("Загружаю оценки…")
        error != null -> ErrorBox(error!!) { reload++ }
        marks.isEmpty() -> EmptyState("За текущую четверть оценок нет")
        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text(
                    "${quarter.third} · ${MeshCore.dateShort(quarter.first)} — ${MeshCore.dateShort(quarter.second)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            days.forEach { (day, dayMarks) ->
                item(key = "day-$day") {
                    Text(
                        fullDateRu(day),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(dayMarks.sortedByDescending { it.str("controlForm") }) { mark ->
                    MarkRow(mark) { onMark(mark.str("id")) }
                }
            }
        }
    }
}

@Composable
private fun MarkRow(mark: JSONObject, onClick: () -> Unit) {
    Panel(onClick = onClick) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                mark.optText("markText"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Column(Modifier.weight(1f)) {
                Text(mark.optText("subjectName"), style = MaterialTheme.typography.titleSmall)
                Text(
                    mark.str("controlForm"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Вкладка «По предмету»: итоговые карточки предметов с оценками и средним баллом. */
@Composable
private fun MarksBySubjectTab(
    client: MeshClient,
    store: LinuxSessionStore,
    onSubject: (JSONObject) -> Unit,
    onMark: (String) -> Unit,
) {
    var subjects by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            subjects = withContext(Dispatchers.IO) {
                client.getSubjectMarksDetailed(store.studentId).objects()
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить предметы"
        } finally {
            loading = false
        }
    }

    when {
        loading -> LoadingBox("Загружаю предметы…")
        error != null -> ErrorBox(error!!) { reload++ }
        subjects.isEmpty() -> EmptyState("Предметов с оценками нет")
        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(subjects) { subject ->
                SubjectCard(subject, onMark = onMark) { onSubject(subject) }
            }
        }
    }
}

@Composable
private fun SubjectCard(subject: JSONObject, onMark: (String) -> Unit, onClick: () -> Unit) {
    val average = subject.num("averageByAll") ?: subject.num("average")
    val period = currentPeriod(subject)
    Panel(onClick = onClick) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(subject.optText("subjectName"), style = MaterialTheme.typography.titleMedium)
                period?.let {
                    Text(
                        periodLabel(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    average?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "—",
                    style = MaterialTheme.typography.titleLarge,
                    color = averageColor(average),
                )
                Text("средний балл", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        MarkValuesRow(subject.optJSONArray("marks")?.objects().orEmpty().take(14), onMark)
    }
}

@Composable
private fun MarkValuesRow(marks: List<JSONObject>, onMark: (String) -> Unit) {
    if (marks.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        marks.forEach { mark ->
            val id = mark.str("id")
            // Как и во вкладке «По дате»: клик по оценке открывает её карточку.
            Surface(
                onClick = { if (id.isNotBlank()) onMark(id) },
                enabled = id.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ) {
                Text(
                    mark.optText("markText"),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (mark.num("value")?.let { it < 4 } == true) StatusPending else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Карточка предмета: оценки за текущий период и средний балл (референс 3). */
@Composable
private fun SubjectMarksDetail(subject: JSONObject, onMark: (String) -> Unit, onBack: () -> Unit) {
    val period = currentPeriod(subject)
    val marks = (period?.optJSONArray("marks") ?: subject.optJSONArray("marks"))?.objects().orEmpty()
    val average = period?.num("value") ?: subject.num("averageByAll") ?: subject.num("average")

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onBack) { Text("← К предметам") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        subject.optText("subjectName"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    period?.let {
                        Text(
                            periodLabel(it),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                Panel {
                    MarkValuesRow(marks.take(30), onMark)
                    if (marks.isEmpty()) Text("Оценок за период нет")
                }
            }
            item {
                Panel {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Средний балл за ${period?.str("title").orEmpty().ifBlank { "период" }}")
                        Text(
                            average?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "—",
                            style = MaterialTheme.typography.titleLarge,
                            color = averageColor(average),
                        )
                    }
                }
            }
        }
    }
}

private fun currentPeriod(subject: JSONObject): JSONObject? {
    val periods = subject.optJSONArray("periods")?.objects().orEmpty()
    if (periods.isEmpty()) return null
    val today = MeshCore.today()
    return periods.firstOrNull { period ->
        val start = period.str("startIso").ifBlank { period.str("start") }.take(10)
        val end = period.str("endIso").ifBlank { period.str("end") }.take(10)
        start.isNotBlank() && end.isNotBlank() && today >= start && today <= end
    } ?: periods.lastOrNull()
}

private fun periodLabel(period: JSONObject): String {
    val title = period.str("title")
    val start = period.str("startIso").ifBlank { period.str("start") }.take(10)
    val end = period.str("endIso").ifBlank { period.str("end") }.take(10)
    return if (start.isNotBlank() && end.isNotBlank()) {
        "$title · ${MeshCore.dateShort(start)} — ${MeshCore.dateShort(end)}"
    } else {
        title
    }
}

private fun averageColor(value: Double?): androidx.compose.ui.graphics.Color = when {
    value == null -> androidx.compose.ui.graphics.Color(0xFF9CA3AF)
    value < 3.5 -> androidx.compose.ui.graphics.Color(0xFFFF8A80)
    value < 4.5 -> StatusPending
    else -> androidx.compose.ui.graphics.Color(0xFF7EE2B8)
}

/** Учебная четверть по дате: сентябрь–октябрь, ноябрь–декабрь и т.д. */
private fun currentQuarter(today: String): Triple<String, String, String> {
    val calendar = MeshCore.parseIso(today)
    val year = calendar.get(java.util.Calendar.YEAR)
    val month = calendar.get(java.util.Calendar.MONTH) + 1
    return when (month) {
        9, 10 -> Triple("$year-09-01", "$year-10-31", "Первая четверть")
        11, 12 -> Triple("$year-11-01", "$year-12-31", "Вторая четверть")
        1, 2, 3 -> Triple("$year-01-01", "$year-03-31", "Третья четверть")
        4, 5 -> Triple("$year-04-01", "$year-05-31", "Четвёртая четверть")
        else -> Triple(MeshCore.schoolYearStart(today), today, "Текущий период")
    }
}

@Composable
fun HomeworksScreen(client: MeshClient, store: LinuxSessionStore) {
    var from by remember { mutableStateOf(mondayOf(MeshCore.today())) }
    var to by remember { mutableStateOf(MeshCore.addDays(mondayOf(MeshCore.today()), 27)) }
    var items by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var openHomework by remember { mutableStateOf<JSONObject?>(null) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(from, to, reload) {
        loading = true
        error = null
        try {
            items = withContext(Dispatchers.IO) { client.getHomeworks(store.studentId, from, to) }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить домашние задания"
        } finally {
            loading = false
        }
    }

    // Карточка ДЗ открывается в отдельном экране: описание, файлы и ЦДЗ.
    val detail = openHomework
    if (detail != null) {
        HomeworkDetailScreen(
            client = client,
            store = store,
            homework = detail,
            onBack = {
                openHomework = null
                reload++
            },
        )
        return
    }

    // ДЗ сгруппированы по дню сдачи: понедельник…пятница, затем следующая неделя.
    val groups = remember(items) {
        items
            .groupBy { it.str("dueDate").take(10) }
            .toList()
            .sortedWith(compareBy({ it.first.isBlank() }, { it.first }))
    }

    fun toggle(homework: JSONObject, done: Boolean) {
        val entryStudentId = homework.str("entryStudentId")
        if (entryStudentId.isBlank() || busyId != null) return
        busyId = entryStudentId
        scope.launch {
            actionError = null
            try {
                withContext(Dispatchers.IO) {
                    client.setHomeworkDone(
                        entryStudentId,
                        homework.str("entryType").ifBlank { "OO" },
                        done,
                    )
                }
                homework.put("isDone", done)
                items = items.toList()
            } catch (e: Exception) {
                actionError = e.message ?: "Не удалось сохранить отметку"
            } finally {
                busyId = null
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = {
                from = MeshCore.addDays(from, -7)
                to = MeshCore.addDays(to, -7)
            }) { Text("‹ неделя") }
            Text(
                "${MeshCore.dateShort(from)} — ${MeshCore.dateShort(to)}",
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedButton(onClick = {
                from = MeshCore.addDays(from, 7)
                to = MeshCore.addDays(to, 7)
            }) { Text("неделя ›") }
            OutlinedButton(onClick = {
                from = mondayOf(MeshCore.today())
                to = MeshCore.addDays(from, 27)
            }) { Text("Сегодня") }
        }

        actionError?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        when {
            loading -> LoadingBox("Загружаю ДЗ…")
            error != null -> ErrorBox(error!!) { reload++ }
            items.isEmpty() -> EmptyState("Домашних заданий нет")
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                groups.forEach { (day, dayItems) ->
                    item(key = "day-$day") {
                        Text(
                            weekdayDate(day),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
                        )
                    }
                    items(dayItems) { homework ->
                        HomeworkRow(
                            homework = homework,
                            busy = busyId == homework.str("entryStudentId"),
                            onToggle = { done -> toggle(homework, done) },
                            onClick = { openHomework = homework },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeworkRow(
    homework: JSONObject,
    busy: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val done = homework.bool("isDone")
    val materials = homework.optJSONArray("materials")?.objects().orEmpty()
        .filter { it.str("type").lowercase(Locale.US) !in ATTACHMENT_TYPES }
        .filter { it.str("title").isNotBlank() || it.str("typeName").isNotBlank() }
    val filesCount = homework.optJSONArray("attachments")?.length() ?: 0
    val description = homework.str("description").trim().let { if (it == ".") "" else it }

    Panel(onClick = onClick) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.width(190.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    homework.optText("subjectName"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Сдать: ${MeshCore.dateShort(homework.str("dueDate"))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Checkbox(
                checked = done,
                onCheckedChange = onToggle,
                enabled = !busy && homework.str("entryStudentId").isNotBlank(),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (description.isNotBlank()) {
                    Text(description, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                if (materials.isNotEmpty()) {
                    Text(
                        materialsLabel(materials.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusPending,
                    )
                }
                if (filesCount > 0) {
                    Text(
                        "Файлов: $filesCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
