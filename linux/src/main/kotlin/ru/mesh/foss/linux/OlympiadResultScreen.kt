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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import ru.mesh.foss.core.DateText
import ru.mesh.foss.core.cdz.CdzResultTask
import ru.mesh.foss.core.olympiads.OlympiadText
import ru.mesh.foss.core.olympiads.ProgrammingResultData
import ru.mesh.foss.core.olympiads.ProgrammingResultTask

/** Нативный результат олимпиадной попытки (uchebnik и vrlabs/programming). */
@Composable
fun OlympiadResultScreen(
    store: LinuxSessionStore,
    title: String,
    link: String,
    onBack: () -> Unit,
) {
    var data by remember(link) { mutableStateOf<OlympiadAttemptData?>(null) }
    var loading by remember(link) { mutableStateOf(true) }
    var error by remember(link) { mutableStateOf<String?>(null) }
    var reload by remember(link) { mutableIntStateOf(0) }

    LaunchedEffect(link, reload) {
        loading = true
        error = null
        try {
            data = loadOlympiadAttempt(store, link)
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить результат"
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = onBack) { Text("← К олимпиаде") }
            Text(
                title.ifBlank { "Результат олимпиады" },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
        }

        when {
            loading -> LoadingBox("Загружаю результат…")
            error != null -> ErrorBox(error!!) { reload++ }
            else -> {
                val result = data
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val programming = result?.programming
                    if (programming != null) {
                        item { ProgrammingSummary(programming) }
                        items(programming.tasks) { task -> ProgrammingTaskCard(task) }
                    } else {
                        item { AttemptSummary(result?.info) }
                        items(result?.tasks.orEmpty()) { task -> AttemptTaskCard(task) }
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ProgrammingSummary(data: ProgrammingResultData) {
    Panel(data.title.ifBlank { "Результат" }) {
        if (data.score != null) {
            Text(
                "Баллы: ${fmt(data.score)}" + (data.maxScore?.let { " из ${fmt(it)}" } ?: ""),
                style = MaterialTheme.typography.titleLarge,
            )
        }
        data.status?.takeIf { it.isNotBlank() }?.let { Text("Статус: $it") }
        data.completedAt?.takeIf { it.isNotBlank() }?.let {
            Text("Завершено: ${DateText.formatDateTime(it)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            "Верно: ${data.correct} · частично: ${data.partial} · неверно: ${data.incorrect}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        data.description?.takeIf { it.isNotBlank() }?.let { Text(OlympiadText.stripHtml(it)) }
    }
}

@Composable
private fun ProgrammingTaskCard(task: ProgrammingResultTask) {
    Panel("Задание ${task.number}. ${task.name.ifBlank { "Без названия" } }") {
        val score = task.score
        if (score != null || task.maxScore != null) {
            Text(
                "Баллы: ${fmt(score ?: 0.0)} из ${fmt(task.maxScore ?: 0.0)}",
                fontWeight = FontWeight.SemiBold,
            )
        }
        task.checkResult?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        task.description?.takeIf { it.isNotBlank() }?.let {
            Text(OlympiadText.stripHtml(it).take(600))
        }
        task.answer?.takeIf { it.isNotBlank() }?.let { Text("Ответ: $it") }
        task.sourceCode?.takeIf { it.isNotBlank() }?.let {
            Text("Код решения:", style = MaterialTheme.typography.labelSmall)
            Text(it.take(1500), style = MaterialTheme.typography.bodySmall)
        }
        task.teacherComment?.takeIf { it.isNotBlank() }?.let {
            Text("Комментарий учителя: $it", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun AttemptSummary(info: JSONObject?) {
    Panel("Результат попытки") {
        if (info == null) {
            Text("Сводка недоступна")
            return@Panel
        }
        val got = info.optDouble("got_score", Double.NaN)
        val max = info.optDouble("max_score", Double.NaN)
        if (!got.isNaN()) {
            Text(
                "Баллы: ${fmt(got)}" + (if (!max.isNaN()) " из ${fmt(max)}" else ""),
                style = MaterialTheme.typography.titleLarge,
            )
        }
        info.optString("finished_at").takeIf { it.isNotBlank() && it != "null" }?.let {
            Text("Завершено: ${DateText.formatDateTime(it)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun AttemptTaskCard(task: CdzResultTask) {
    Panel {
        Text(
            "Баллы: ${fmt(task.score)} из ${fmt(task.maxScore)}",
            fontWeight = FontWeight.SemiBold,
        )
        val question = resultQuestionText(task.question)
        if (question.isNotBlank()) Text(question)
        task.feedback?.optString("correctness")?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        task.status.takeIf { it.isNotBlank() }?.let {
            Text("Статус: $it", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Текст условия из `question_elements` результата: только текстовые блоки. */
private fun resultQuestionText(question: JSONArray): String {
    val parts = mutableListOf<String>()
    for (index in 0 until question.length()) {
        val element = question.optJSONObject(index) ?: continue
        val text = element.optString("text").takeIf { it.isNotBlank() }
            ?: element.optString("content").takeIf { it.isNotBlank() }
            ?: continue
        parts += OlympiadText.stripHtml(text)
    }
    return parts.filter { it.isNotBlank() }.joinToString("\n").take(800)
}
