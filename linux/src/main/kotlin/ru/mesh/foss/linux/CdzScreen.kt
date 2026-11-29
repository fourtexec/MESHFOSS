@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package ru.mesh.foss.linux

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import ru.mesh.foss.core.cdz.CdzGridValue
import ru.mesh.foss.core.cdz.CdzInlineSelection
import ru.mesh.foss.core.cdz.CdzOption
import ru.mesh.foss.core.cdz.CdzTask
import ru.mesh.foss.core.cdz.answerType
import ru.mesh.foss.core.cdz.cdzAbsoluteUrl
import ru.mesh.foss.core.cdz.cdzAtomicMediaType
import ru.mesh.foss.core.cdz.gridAnswer
import ru.mesh.foss.core.cdz.hasAnswer
import ru.mesh.foss.core.cdz.inlineAnswer
import ru.mesh.foss.core.cdz.inlineSelections
import ru.mesh.foss.core.cdz.isGapMatchText
import ru.mesh.foss.core.cdz.isInlineChoice
import ru.mesh.foss.core.cdz.matchAnswer
import ru.mesh.foss.core.cdz.orderIds
import ru.mesh.foss.core.cdz.parseGrid
import ru.mesh.foss.core.cdz.parseGridValues
import ru.mesh.foss.core.cdz.parseInlineChoices
import ru.mesh.foss.core.cdz.parseMatch
import ru.mesh.foss.core.cdz.parseMathContent
import ru.mesh.foss.core.cdz.parseOptions
import ru.mesh.foss.core.cdz.parseResultTasks
import ru.mesh.foss.core.cdz.parseTable
import ru.mesh.foss.core.cdz.parseTableValues
import ru.mesh.foss.core.cdz.parseTasks
import ru.mesh.foss.core.cdz.prefillAnswers
import ru.mesh.foss.core.cdz.selectedOptionIds
import ru.mesh.foss.core.cdz.tableAnswer
import ru.mesh.foss.core.cdz.textAnswer
import ru.mesh.foss.data.CdzNativeClient
import ru.mesh.foss.data.MeshClient

/** Одно ЦДЗ конкретного домашнего задания. */
internal data class CdzEntry(
    val title: String,
    val subject: String,
    val typeName: String,
    /** `homework_entry_id` — именно его ждёт partners/v1/homeworks/launch. */
    val entryId: String,
    val materialId: String,
    val due: String,
)

internal fun cdzClient(store: LinuxSessionStore, pageUrl: String): CdzNativeClient {
    val jar = store.cookieJar()
    return CdzNativeClient(
        pageUrl = pageUrl,
        token = jar["aupd_token"] ?: store.token,
        profileId = store.studentId,
        userId = jar["obr_id"],
        personId = store.personId,
        cookies = jar,
        onCookiesChanged = { fresh -> store.updateCookies(fresh) },
    )
}

@Composable
internal fun CdzRunner(
    client: MeshClient,
    store: LinuxSessionStore,
    entry: CdzEntry,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    var api by remember { mutableStateOf<CdzNativeClient?>(null) }
    var challenge by remember { mutableStateOf("") }
    var attemptId by remember { mutableStateOf(0L) }
    var tasks by remember { mutableStateOf<List<CdzTask>>(emptyList()) }
    var current by remember { mutableIntStateOf(0) }
    var answers by remember { mutableStateOf<Map<Long, JSONObject>>(emptyMap()) }
    var saved by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var draftVersion by remember { mutableIntStateOf(0) }
    var score by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var attemptCount by remember { mutableIntStateOf(0) }
    var lastAttemptId by remember { mutableStateOf<String?>(null) }
    var history by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var viewResult by remember { mutableStateOf<JSONObject?>(null) }
    var started by remember { mutableStateOf(false) }
    var autoPrefill by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    fun startAttempt(target: CdzNativeClient, challengeId: String) {
        scope.launch {
            busy = true
            error = null
            try {
                val attempt = withContext(Dispatchers.IO) { target.startAttempt(challengeId) }
                val parsed = parseTasks(attempt)
                if (parsed.isEmpty()) throw IllegalStateException("В попытке нет заданий")
                attemptId = attempt.optLong("challenge_attempt_id")
                tasks = parsed
                current = 0
                answers = emptyMap()
                saved = emptySet()
                score = null
                draftVersion++
                loading = false
                started = true
                // Продолжение незавершённой попытки: подставляем ответы из прошлых,
                // как в Android 2.6.2 (проверить и сохранить нужно вручную).
                if (lastAttemptId != null) autoPrefill = true
            } catch (e: Exception) {
                error = e.message ?: "Не удалось начать попытку"
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(entry.materialId, reload) {
        loading = true
        error = null
        try {
            val prepared = withContext(Dispatchers.IO) {
                val launchUrl = client.launchHomeworkMaterial(entry.entryId, entry.materialId)
                val pageUrl = cdzClient(store, launchUrl).derivePageUrl(launchUrl) ?: launchUrl
                val id = Regex("/exam/challenge/(\\d+)")
                    .find(pageUrl)?.groupValues?.getOrNull(1)
                    ?: throw IllegalStateException("В ссылке ЦДЗ нет номера задания")
                val active = cdzClient(store, pageUrl)
                if (!active.refreshSession()) {
                    throw IllegalStateException("Сессия ЦДЗ не подтверждена. Перезайдите в аккаунт.")
                }
                Triple(active, id, active.checkAttempts(id))
            }
            api = prepared.first
            challenge = prepared.second
            loading = false
            attemptCount = prepared.third.optInt("number_of_attempt", 0)
            lastAttemptId = prepared.third.optString("last_attempt_id")
                .takeIf { it.isNotBlank() && it != "null" }
            history = withContext(Dispatchers.IO) {
                runCatching {
                    prepared.first.attemptHistory(challenge)
                        .optJSONArray("attempts")?.objects().orEmpty()
                        .sortedByDescending { it.optLong("attempt_id") }
                }.getOrDefault(emptyList())
            }
            message = if (attemptCount > 0) {
                "Попыток: $attemptCount" + if (lastAttemptId != null) " · есть незавершённая" else ""
            } else {
                "Попыток ещё не было"
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось открыть ЦДЗ"
            loading = false
        }
    }

    fun saveCurrent() {
        val target = api ?: return
        val task = tasks.getOrNull(current) ?: return
        val answer = answers[task.id] ?: JSONObject()
        if (!hasAnswer(answer)) {
            message = "Ответ пустой"
            return
        }
        if (busy) return
        scope.launch {
            busy = true
            try {
                withContext(Dispatchers.IO) { target.refreshSession() }
                withContext(Dispatchers.IO) { target.sendAnswer(task.id, attemptId, answer) }
                saved = saved + task.id
                message = "Ответ сохранён"
            } catch (e: Exception) {
                message = e.message ?: "Не удалось сохранить ответ"
            } finally {
                busy = false
            }
        }
    }

    fun finish() {
        val target = api ?: return
        if (busy) return
        scope.launch {
            busy = true
            try {
                withContext(Dispatchers.IO) { target.refreshSession() }
                withContext(Dispatchers.IO) { target.completeAttempt(challenge) }
                val result = runCatching {
                    withContext(Dispatchers.IO) { target.attemptResult(challenge, attemptId) }
                }.getOrDefault(JSONObject())
                val info = result.optJSONObject("attempt_info")
                score = (info?.optInt("got_score", -1) ?: -1) to (info?.optInt("max_score", -1) ?: -1)
            } catch (e: Exception) {
                message = e.message ?: "Не удалось завершить попытку"
            } finally {
                busy = false
            }
        }
    }

    fun prefill() {
        val target = api ?: return
        if (busy) return
        scope.launch {
            busy = true
            try {
                val previous = withContext(Dispatchers.IO) {
                    val history = target.attemptHistory(challenge)
                    val attempts = history.optJSONArray("attempts")?.objects().orEmpty()
                        .sortedByDescending { it.optLong("attempt_id") }
                    val collected = mutableListOf<ru.mesh.foss.core.cdz.CdzResultTask>()
                    attempts.take(5).forEach { item ->
                        val id = item.optLong("attempt_id")
                        if (id <= 0L) return@forEach
                        val result = runCatching { target.attemptResult(challenge, id) }.getOrNull()
                            ?: return@forEach
                        collected += parseResultTasks(result)
                    }
                    collected
                }
                val drafts = prefillAnswers(tasks, previous, answers, saved)
                if (drafts.isEmpty()) {
                    message = "Подходящих ответов из прошлых попыток не нашлось"
                } else {
                    answers = answers + drafts
                    draftVersion++
                    message = "Подставлено ответов: ${drafts.size}. Проверьте и сохраните вручную."
                }
            } catch (e: Exception) {
                message = e.message ?: "Не удалось прочитать прошлые попытки"
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(autoPrefill) {
        if (autoPrefill) {
            autoPrefill = false
            prefill()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = onBack) { Text("← Назад") }
            Column(Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    listOf(entry.subject, entry.typeName).filter { it.isNotBlank() }.joinToString(" · "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (busy) LinearProgressIndicator(Modifier.widthIn(max = 160.dp))
        }

        val result = score
        if (result != null) {
            Panel("Попытка завершена") {
                Text(
                    if (result.first >= 0) "Баллы: ${result.first} из ${result.second}" else "Баллы станут известны позже",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { score = null; onBack() }) { Text("К заданию") }
                    if (api != null && challenge.isNotBlank()) {
                        Button(onClick = { score = null; startAttempt(api!!, challenge) }) {
                            Text("Ещё попытка")
                        }
                    }
                }
            }
            return@Column
        }

        val previous = viewResult
        if (previous != null) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.padding(bottom = 8.dp)) {
                    OutlinedButton(onClick = { viewResult = null }) { Text("← К попыткам") }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { AttemptSummary(previous.optJSONObject("attempt_info")) }
                    items(parseResultTasks(previous)) { task -> AttemptTaskCard(task) }
                }
            }
            return@Column
        }

        when {
            loading -> LoadingBox("Готовлю попытку…")
            error != null -> ErrorBox(error!!) {
                error = null
                loading = true
                reload++
            }

            !started -> {
                Panel("Попытки") {
                    Text(
                        if (attemptCount > 0) "Попыток: $attemptCount" else "Попыток ещё не было",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (lastAttemptId != null) {
                        Text(
                            "На сервере есть незавершённая попытка — её можно продолжить.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "Попытка создаётся только по кнопке, автоматического старта нет.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Button(
                        onClick = { api?.let { startAttempt(it, challenge) } },
                        enabled = !busy && api != null,
                    ) {
                        Text(if (lastAttemptId != null) "Продолжить попытку" else "Начать попытку")
                    }
                    if (history.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Прошлые попытки", style = MaterialTheme.typography.titleSmall)
                        history.forEach { attempt ->
                            val id = attempt.optLong("attempt_id")
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Попытка #$id")
                                    attempt.optString("started_at")
                                        .takeIf { it.isNotBlank() && it != "null" }
                                        ?.let {
                                            Text(
                                                ru.mesh.foss.core.DateText.formatDateTime(it),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            viewResult = runCatching {
                                                withContext(Dispatchers.IO) {
                                                    api?.attemptResult(challenge, id)
                                                }
                                            }.getOrNull()
                                            busy = false
                                        }
                                    },
                                    enabled = !busy,
                                ) { Text("Просмотр") }
                            }
                        }
                    }
                }
            }

            tasks.isEmpty() -> EmptyState("Заданий нет")
            else -> {
                val task = tasks[current]
                Text(
                    "Задание ${current + 1} из ${tasks.size} · сохранено ${saved.size}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                    Panel {
                        CdzQuestionView(task.question)
                    }
                    Spacer(Modifier.height(8.dp))
                    key(task.id, draftVersion) {
                        CdzAnswerEditor(
                            task = task,
                            answer = answers[task.id] ?: JSONObject(),
                            onChange = { next ->
                                answers = if (hasAnswer(next)) answers + (task.id to next) else answers - task.id
                                if (task.id in saved) saved = saved - task.id
                            },
                        )
                    }
                }

                message?.let {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { current = (current - 1).coerceAtLeast(0) },
                        enabled = current > 0,
                    ) { Text("‹") }
                    OutlinedButton(
                        onClick = { current = (current + 1).coerceAtMost(tasks.lastIndex) },
                        enabled = current < tasks.lastIndex,
                    ) { Text("›") }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = ::prefill, enabled = !busy) { Text("Из прошлых попыток") }
                    Button(onClick = ::saveCurrent, enabled = !busy) {
                        Text(if (task.id in saved) "Сохранить снова" else "Сохранить")
                    }
                    Button(onClick = ::finish, enabled = !busy) { Text("Завершить") }
                }
            }
        }
    }
}

@Composable
private fun CdzQuestionView(elements: JSONArray) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (index in 0 until elements.length()) {
            val block = elements.optJSONObject(index) ?: continue
            CdzBlock(block)
        }
    }
}

@Composable
private fun CdzBlock(block: JSONObject) {
    val type = block.optString("type")
    when {
        type == "content/atomic" -> {
            when (cdzAtomicMediaType(block)) {
                "image" -> RemoteImage(
                    cdzAbsoluteUrl(
                        block.optString("file_url")
                            .ifBlank { block.optString("relative_url") }
                            .ifBlank { block.optString("preview_url") }
                            .ifBlank { block.optString("url") }
                    )
                )
                "video" -> {
                    val url = cdzAbsoluteUrl(
                        block.optString("file_url")
                            .ifBlank { block.optString("relative_url") }
                            .ifBlank { block.optString("url") }
                    )
                    if (url.isNotBlank()) {
                        OutlinedButton(onClick = { openExternal(url) }) { Text("Открыть видео") }
                    }
                }
            }
        }

        type.startsWith("content/math") || block.optString("atomic_type") == "math" -> {
            val math = parseMathContent(block.optString("content").ifBlank { block.optString("text") })
            if (math.isNotBlank()) Text(math, style = MaterialTheme.typography.bodyLarge)
        }

        else -> {
            block.optString("text").takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyLarge)
            }
            val parts = block.optJSONArray("content") ?: return
            for (index in 0 until parts.length()) {
                val part = parts.optJSONObject(index) ?: continue
                CdzBlock(part)
            }
        }
    }
}

@Composable
private fun CdzAnswerEditor(
    task: CdzTask,
    answer: JSONObject,
    onChange: (JSONObject) -> Unit,
) {
    val type = answerType(task.answer).ifBlank { task.type }
    when {
        type == "answer/choice" || type == "answer/multiple" ->
            ChoiceAnswer(task, answer, onChange, multiple = type == "answer/multiple")

        type in setOf(
            "answer/string", "answer/string/multiple", "answer/free",
            "answer/number", "answer/number/interval",
        ) -> TextAnswerEditor(task, answer, onChange)

        type == "answer/order" -> OrderAnswer(task, answer, onChange)
        type == "answer/table" -> TableAnswer(task, answer, onChange)
        type == "answer/grid" -> GridAnswer(task, answer, onChange)
        type == "answer/match" -> MatchAnswer(task, answer, onChange)
        isInlineChoice(type) -> InlineAnswer(task, answer, onChange)
        else -> Text(
            "Тип «$type» пока не поддержан в Linux-версии. Ответ можно вставить вручную.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChoiceAnswer(
    task: CdzTask,
    answer: JSONObject,
    onChange: (JSONObject) -> Unit,
    multiple: Boolean,
) {
    val options = remember(task.id) { parseOptions(task.answer) }
    val selected = selectedOptionIds(answer)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (option.imageUrl.isNotBlank()) {
                    RemoteImage(option.imageUrl, Modifier.size(160.dp))
                }
                Chip(option.text.ifBlank { option.id }, selected = option.id in selected) {
                val next = if (multiple) {
                    val ids = selected.toMutableSet()
                    if (!ids.add(option.id)) ids.remove(option.id)
                    if (ids.isEmpty()) JSONObject()
                    else JSONObject().put("@answer_type", task.type)
                        .put("ids", JSONArray().apply { ids.forEach { put(it) } })
                } else {
                    JSONObject().put("@answer_type", task.type).put("id", option.id)
                }
                    onChange(next)
                }
            }
        }
    }
}

@Composable
private fun TextAnswerEditor(task: CdzTask, answer: JSONObject, onChange: (JSONObject) -> Unit) {
    var value by remember(task.id) { mutableStateOf(textAnswer(answer)) }

    fun emit(next: String) {
        if (next.isBlank()) {
            onChange(JSONObject())
            return
        }
        val body = when (task.type) {
            "answer/free" -> JSONObject()
                .put("@answer_type", task.type)
                .put("string", next)
                .put("files", JSONArray())
            "answer/number", "answer/number/interval" -> JSONObject()
                .put("@answer_type", task.type)
                .put(
                    "number",
                    if (task.type == "answer/number") {
                        val number = next.toDoubleOrNull()
                        JSONArray().put(
                            when {
                                number == null -> next
                                number % 1.0 == 0.0 -> number.toLong()
                                else -> number
                            }
                        )
                    } else {
                        next
                    },
                )
            else -> JSONObject()
                .put("@answer_type", task.type)
                .put("string", JSONArray().put(next))
                .put("caseSensitive", false)
        }
        onChange(body)
    }

    OutlinedTextField(
        value = value,
        onValueChange = { next -> value = next; emit(next.trim()) },
        label = { Text("Ваш ответ") },
        minLines = 1,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun OrderAnswer(task: CdzTask, answer: JSONObject, onChange: (JSONObject) -> Unit) {
    val options = remember(task.id) { parseOptions(task.answer) }
    val order = orderIds(answer, options).toMutableList()

    fun move(index: Int, delta: Int) {
        val target = index + delta
        if (target !in order.indices) return
        val item = order.removeAt(index)
        order.add(target, item)
        onChange(
            JSONObject()
                .put("@answer_type", task.type)
                .put("ids_order", JSONArray().apply { order.forEach { put(it) } })
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Расставьте по порядку", color = MaterialTheme.colorScheme.onSurfaceVariant)
        order.forEachIndexed { index, id ->
            val text = options.firstOrNull { it.id == id }?.text ?: id
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${index + 1}.", style = MaterialTheme.typography.bodyMedium)
                Text(text, Modifier.weight(1f))
                OutlinedButton(onClick = { move(index, -1) }, enabled = index > 0) { Text("↑") }
                OutlinedButton(onClick = { move(index, 1) }, enabled = index < order.lastIndex) { Text("↓") }
            }
        }
    }
}

@Composable
private fun TableAnswer(task: CdzTask, answer: JSONObject, onChange: (JSONObject) -> Unit) {
    val table = remember(task.id) { parseTable(task.answer) }
    if (table == null) {
        Text("Таблица недоступна", color = MaterialTheme.colorScheme.error)
        return
    }
    val values = parseTableValues(answer).toMutableMap()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in 0 until table.rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                for (column in 0 until table.columns) {
                    val label = table.value(row, column)
                    if (table.isInput(row, column)) {
                        OutlinedTextField(
                            value = values[row to column].orEmpty(),
                            onValueChange = { next ->
                                if (next.isBlank()) values.remove(row to column) else values[row to column] = next
                                onChange(tableAnswer(task.type, values))
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Text(
                            label,
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GridAnswer(task: CdzTask, answer: JSONObject, onChange: (JSONObject) -> Unit) {
    val grid = remember(task.id) { parseGrid(task.answer) }
    if (grid == null) {
        Text("Сетка недоступна", color = MaterialTheme.colorScheme.error)
        return
    }
    val values = parseGridValues(answer).toMutableMap()

    fun commit() {
        onChange(gridAnswer(task.type, values, grid))
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        grid.rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                grid.columns.forEach { column ->
                    val cell = grid.cell(row, column) ?: return@forEach
                    when {
                        !cell.input -> Text(cell.text, Modifier.weight(1f))
                        cell.manualInput -> OutlinedTextField(
                            value = values[row to column]?.manual.orEmpty(),
                            onValueChange = { next ->
                                values[row to column] = (values[row to column] ?: CdzGridValue()).copy(manual = next)
                                commit()
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        else -> {
                            val selected = values[row to column]?.optionIds.orEmpty()
                            Column(Modifier.weight(1f)) {
                                cell.options.forEach { option ->
                                    Chip(
                                        option.text.ifBlank { option.id },
                                        selected = option.id in selected,
                                    ) {
                                        val currentIds = selected.toMutableList()
                                        if (!currentIds.remove(option.id)) {
                                            if (cell.multiple) currentIds += option.id else currentIds.clear().also { currentIds += option.id }
                                        }
                                        values[row to column] =
                                            (values[row to column] ?: CdzGridValue()).copy(optionIds = currentIds)
                                        commit()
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

@Composable
private fun MatchAnswer(task: CdzTask, answer: JSONObject, onChange: (JSONObject) -> Unit) {
    val options = remember(task.id) { parseOptions(task.answer) }
    val sources = options.filter { it.source }
    val targets = options.filter { !it.source }
    val pairs = parseMatch(answer).toMutableMap()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        sources.forEach { source ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(source.text.ifBlank { source.id }, Modifier.weight(1f))
                var open by remember(source.id) { mutableStateOf(false) }
                val selectedText = targets.firstOrNull { it.id == pairs[source.id] }?.text ?: "Выбрать"
                OutlinedButton(onClick = { open = true }) { Text(selectedText) }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    targets.forEach { target ->
                        DropdownMenuItem(
                            text = { Text(target.text.ifBlank { target.id }) },
                            onClick = {
                                pairs[source.id] = target.id
                                onChange(matchAnswer(pairs))
                                open = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineAnswer(task: CdzTask, answer: JSONObject, onChange: (JSONObject) -> Unit) {
    val choices = remember(task.id) { parseInlineChoices(task.answer) }
    if (choices.isEmpty()) {
        Text("Пропуски не найдены", color = MaterialTheme.colorScheme.error)
        return
    }
    val selections = inlineSelections(answer).toMutableMap()

    fun commit() {
        val list = selections.mapNotNull { (positionId, optionId) ->
            val choice = choices.firstOrNull { it.positionId == positionId } ?: return@mapNotNull null
            CdzInlineSelection(choice.textId, positionId, optionId)
        }
        onChange(inlineAnswer(task.type, list))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.sortedBy { it.position }.forEachIndexed { index, choice ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Пропуск ${index + 1}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    choice.options.forEach { option: CdzOption ->
                        Chip(option.text.ifBlank { option.id }, selected = selections[choice.positionId] == option.id) {
                            selections[choice.positionId] = option.id
                            commit()
                        }
                    }
                }
            }
        }
    }
}
