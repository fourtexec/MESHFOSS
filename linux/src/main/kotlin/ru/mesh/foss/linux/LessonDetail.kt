package ru.mesh.foss.linux

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.data.MeshClient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Карточка урока: тема, тип, время, кабинет, учитель и домашнее задание. */
@Composable
fun LessonDetailScreen(
    client: MeshClient,
    store: LinuxSessionStore,
    lesson: JSONObject,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val date = lesson.str("date")
    val begin = lesson.str("begin")
    val end = lesson.str("end")
    val timeRange = listOf(begin, end).filter { it.isNotBlank() }.joinToString(" - ")

    var homework by remember(lesson) { mutableStateOf<JSONObject?>(null) }
    var loadingHomework by remember(lesson) { mutableStateOf(true) }
    var openHomework by remember(lesson) { mutableStateOf<JSONObject?>(null) }
    var done by remember(lesson) { mutableStateOf(false) }
    var saving by remember(lesson) { mutableStateOf(false) }
    var error by remember(lesson) { mutableStateOf<String?>(null) }

    LaunchedEffect(lesson) {
        loadingHomework = true
        homework = withContext(Dispatchers.IO) {
            runCatching { client.getHomeworks(store.studentId, date, date) }
                .getOrDefault(emptyList())
                .firstOrNull { candidate -> lessonMatches(lesson, candidate) }
        }
        done = homework?.bool("isDone") ?: false
        loadingHomework = false
    }

    val detail = openHomework
    if (detail != null) {
        HomeworkDetailScreen(
            client = client,
            store = store,
            homework = detail,
            onBack = { openHomework = null },
        )
        return
    }

    fun toggleDone() {
        val target = homework ?: return
        val entryStudentId = target.str("entryStudentId")
        if (saving || entryStudentId.isBlank()) return
        val next = !done
        scope.launch {
            saving = true
            error = null
            try {
                withContext(Dispatchers.IO) {
                    client.setHomeworkDone(entryStudentId, target.str("entryType").ifBlank { "OO" }, next)
                }
                done = next
            } catch (e: Exception) {
                error = e.message ?: "Не удалось сохранить отметку"
            } finally {
                saving = false
            }
        }
    }

    val theme = lesson.str("theme")
    val description = homework?.str("description")?.trim().orEmpty().ifBlank { lesson.str("homework") }
    val status = lessonStatus(date, begin, end, lesson.bool("isCancelled"))

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = onBack) { Text("← К расписанию") }
            Text(
                listOf(relativeDay(date), timeRange).filter { it.isNotBlank() }.joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Text(lesson.optText("subject"), style = MaterialTheme.typography.titleMedium)
        if (theme.isNotBlank()) {
            Text(
                theme,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
        } else {
            Spacer(Modifier.height(12.dp))
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (theme.isNotBlank()) {
                item {
                    Panel("Тема урока") { Text(theme) }
                }
            }

            item {
                Panel("Об уроке") {
                    LessonInfoRow("Тип мероприятия", "Учебное / Урок")
                    LessonInfoRow(
                        "Дата и время проведения",
                        listOf(MeshCore.dateShort(date), timeRange).filter { it.isNotBlank() }.joinToString(", "),
                    )
                    Text(
                        status.first,
                        style = MaterialTheme.typography.labelSmall,
                        color = status.second,
                    )
                    if (lesson.str("room").isNotBlank()) {
                        LessonInfoRow("Место проведения", lesson.str("room"), accent = true)
                    }
                    val marks = lesson.optJSONArray("marks")?.objects().orEmpty()
                    if (marks.isNotEmpty()) {
                        LessonInfoRow(
                            "Оценки",
                            marks.joinToString(", ") { it.str("markText").ifBlank { fmt(it.opt("value")) } },
                        )
                    }
                }
            }

            if (lesson.str("teacher").isNotBlank()) {
                item {
                    Panel("Учитель") { Text(lesson.str("teacher")) }
                }
            }

            if (loadingHomework || description.isNotBlank() || homework != null) {
                item {
                    Panel("Домашние задания") {
                        when {
                            loadingHomework -> Text("Загружаю задание…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            description.isNotBlank() -> Text(description)
                            else -> Text("Описание не добавлено", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (homework != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Checkbox(
                                    checked = done,
                                    onCheckedChange = { toggleDone() },
                                    enabled = !saving,
                                )
                                Text("Задания выполнены")
                            }
                            Button(
                                onClick = { openHomework = homework },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("В домашнее задание ↗")
                            }
                        }
                        if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun LessonInfoRow(label: String, value: String, accent: Boolean = false) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun lessonMatches(lesson: JSONObject, homework: JSONObject): Boolean {
    val lessonEntry = lesson.str("homeworkId")
    if (lessonEntry.isNotBlank() && lessonEntry == homework.str("entryStudentId")) return true
    val subjectId = lesson.str("subjectId")
    if (subjectId.isNotBlank() && subjectId == homework.str("subjectId")) return true
    val subject = lesson.str("subject")
    val candidate = homework.str("subjectName")
    return subject.isNotBlank() && (
        candidate.equals(subject, ignoreCase = true) ||
            candidate.contains(subject, ignoreCase = true) ||
            subject.contains(candidate, ignoreCase = true)
        )
}

private fun relativeDay(iso: String): String = when (iso) {
    MeshCore.today() -> "Сегодня"
    MeshCore.addDays(MeshCore.today(), 1) -> "Завтра"
    MeshCore.addDays(MeshCore.today(), -1) -> "Вчера"
    else -> weekdayDate(iso)
}

private fun lessonStatus(
    date: String,
    begin: String,
    end: String,
    cancelled: Boolean,
): Pair<String, androidx.compose.ui.graphics.Color> {
    val now = SimpleDateFormat("HH:mm", Locale.US).format(Date())
    val today = MeshCore.today()
    return when {
        cancelled -> "ОТМЕНЁН" to androidx.compose.ui.graphics.Color(0xFFFFB4AB)
        date > today || (date == today && begin > now) -> "ПРЕДСТОЯЩЕЕ" to StatusPending
        date == today && begin <= now && (end.isBlank() || now <= end) ->
            "ИДЁТ СЕЙЧАС" to androidx.compose.ui.graphics.Color(0xFF7EE2B8)
        else -> "ЗАВЕРШЕНО" to androidx.compose.ui.graphics.Color(0xFF9CA3AF)
    }
}
