package ru.mesh.foss.linux

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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

    LaunchedEffect(date, reload) {
        loading = true
        error = null
        try {
            lessons = withContext(Dispatchers.IO) {
                client.getSchedule(store.studentId, date).objects()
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
                items(lessons) { lesson -> LessonCard(lesson) { selectedLesson = lesson } }
            }
        }
    }
}

@Composable
private fun LessonCard(lesson: JSONObject, onClick: () -> Unit) {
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
            }
        }
    }
}

@Composable
fun MarksScreen(client: MeshClient, store: LinuxSessionStore) {
    var from by remember { mutableStateOf(MeshCore.schoolYearStart(MeshCore.today())) }
    var to by remember { mutableStateOf(MeshCore.today()) }
    var marks by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var selectedMark by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(from, to, reload) {
        loading = true
        error = null
        try {
            marks = withContext(Dispatchers.IO) { client.getMarks(store.studentId, from, to) }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить оценки"
        } finally {
            loading = false
        }
    }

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

    val summary = remember(marks) {
        runCatching { MeshCore.summarizeMarks(marks) }.getOrDefault(JSONObject())
    }
    val subjects = summary.optJSONArray("bySubject")?.objects().orEmpty()

    Column(Modifier.fillMaxSize()) {
        SectionHeader(
            "Оценки",
            "${MeshCore.dateShort(from)} — ${MeshCore.dateShort(to)} · ${marks.size} оценок",
        )
        when {
            loading -> LoadingBox("Загружаю оценки…")
            error != null -> ErrorBox(error!!) { reload++ }
            marks.isEmpty() -> EmptyState("Оценок за период нет")
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Panel("Сводка") {
                        LabeledValue("Средняя", summary.numberText("average"))
                        LabeledValue("Взвешенная", summary.numberText("weightedAverage"))
                        LabeledValue("Медиана", summary.numberText("median"))
                        LabeledValue("Лучшая", summary.numberText("best"))
                        LabeledValue("Худшая", summary.numberText("worst"))
                    }
                }
                // Последние оценки: клик открывает детальную карточку с историей и файлами.
                val recent = marks
                    .filter { it.str("id").isNotBlank() }
                    .sortedByDescending { it.str("date") }
                    .take(30)
                if (recent.isNotEmpty()) {
                    item {
                        Text(
                            "Последние оценки",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(recent) { mark ->
                        Panel(onClick = { selectedMark = mark.str("id") }) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(mark.optText("subjectName"), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        listOf(mark.str("controlForm"), MeshCore.dateShort(mark.str("date")))
                                            .filter { it.isNotBlank() && it != "—" }
                                            .joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    mark.optText("markText"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
                items(subjects) { subject ->
                    Panel(subject.optText("subjectName")) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Средняя: ${subject.numberText("average")}")
                            Text("Оценок: ${subject.optInt("count")}")
                        }
                        val values = subject.optJSONArray("marks")?.objects().orEmpty()
                        Text(
                            values.joinToString("  ") { it.optText("markText") },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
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
