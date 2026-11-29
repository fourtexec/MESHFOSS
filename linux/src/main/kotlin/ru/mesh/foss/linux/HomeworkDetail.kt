@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package ru.mesh.foss.linux

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import ru.mesh.foss.core.MeshCdz
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.data.MeshClient
import java.util.Locale

/**
 * Подробности одного домашнего задания: описание, материалы, ЦДЗ и файлы.
 *
 * ЦДЗ открывается только через одноразовую ссылку launch — прямые ссылки без
 * контекста ДЗ не засчитываются (§7 docs/mesh-cdz-api.md).
 */
@Composable
fun HomeworkDetailScreen(
    client: MeshClient,
    store: LinuxSessionStore,
    homework: JSONObject,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val entryId = homework.str("homeworkEntryId")
    val entryStudentId = homework.str("entryStudentId")
    val entryType = homework.str("entryType").ifBlank { "OO" }

    var done by remember(homework) { mutableStateOf(homework.bool("isDone")) }
    var saving by remember(homework) { mutableStateOf(false) }
    var message by remember(homework) { mutableStateOf<String?>(null) }
    var error by remember(homework) { mutableStateOf<String?>(null) }

    var cdz by remember(homework) { mutableStateOf<JSONObject?>(null) }
    var cdzLoading by remember(homework) { mutableStateOf(false) }
    var cdzReload by remember(homework) { mutableIntStateOf(0) }
    var selectedCdz by remember(homework) { mutableStateOf<CdzEntry?>(null) }

    val materials = remember(homework) {
        homework.optJSONArray("materials")?.objects().orEmpty()
            .filter { it.str("type").lowercase(Locale.US) !in ATTACHMENT_TYPES }
            .filter { it.str("title").isNotBlank() || it.str("typeName").isNotBlank() }
    }
    val attachments = remember(homework) {
        homework.optJSONArray("attachments")?.objects().orEmpty()
    }
    val hasCdz = materials.any { it.bool("isCdz") }
    val description = homework.str("description").trim().let { if (it == ".") "" else it }

    LaunchedEffect(homework, cdzReload) {
        if (!hasCdz) return@LaunchedEffect
        cdzLoading = true
        cdz = runCatching {
            withContext(Dispatchers.IO) { client.getCdzStatus(homework, store.personId) }
        }.getOrElse { JSONObject() }
        cdzLoading = false
    }

    val activeCdz = selectedCdz
    if (activeCdz != null) {
        CdzRunner(
            client = client,
            store = store,
            entry = activeCdz,
            onBack = {
                selectedCdz = null
                cdzReload++
            },
        )
        return
    }

    fun openMaterial(material: JSONObject) {
        val materialId = material.str("uuid").ifBlank { material.str("materialId") }
        val direct = material.str("url")
        if (materialId.isBlank() && direct.isBlank()) {
            error = "У материала нет ссылки"
            return
        }
        scope.launch {
            error = null
            message = null
            val target = withContext(Dispatchers.IO) {
                runCatching {
                    if (entryId.isNotBlank() && materialId.isNotBlank()) {
                        client.launchHomeworkMaterial(entryId, materialId)
                    } else {
                        direct
                    }
                }.getOrDefault(direct)
            }
            if (target.isBlank() || !openExternal(target)) {
                error = "Не удалось открыть материал"
            }
        }
    }

    fun toggleDone() {
        if (saving || entryStudentId.isBlank()) return
        val next = !done
        scope.launch {
            saving = true
            error = null
            message = null
            try {
                withContext(Dispatchers.IO) {
                    client.setHomeworkDone(entryStudentId, entryType, next)
                }
                done = next
                message = if (next) "Отмечено выполненным" else "Отметка снята"
            } catch (e: Exception) {
                error = e.message ?: "Не удалось сохранить отметку"
            } finally {
                saving = false
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = onBack) { Text("← К заданиям") }
            Column(Modifier.weight(1f)) {
                Text("Домашнее задание", style = MaterialTheme.typography.titleLarge)
                Text(
                    "К уроку ${homework.optText("subjectName")} ${MeshCore.dateShort(homework.str("dueDate"))}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        val info = message ?: error
        if (info != null) {
            Text(
                info,
                color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Panel("Описание") {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Checkbox(
                            checked = done,
                            onCheckedChange = { toggleDone() },
                            enabled = !saving && entryStudentId.isNotBlank(),
                        )
                        Text(
                            description.ifBlank { "Описание не добавлено" },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Column {
                            Text("Выдано", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(MeshCore.dateShort(homework.str("assignedOn")))
                        }
                        Column {
                            Text("Сдать", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(MeshCore.dateShort(homework.str("dueDate")))
                        }
                    }
                }
            }

            if (materials.isNotEmpty()) {
                item {
                    Row(
                        Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Материалы к ДЗ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "${materials.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusPending,
                        )
                    }
                }
                materials.chunked(2).forEach { row ->
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { material ->
                                MaterialCard(
                                    material = material,
                                    extended = cdz?.optJSONObject(material.str("uuid")),
                                    statusLoading = cdzLoading,
                                    onOpen = {
                                        if (material.bool("isCdz")) {
                                            selectedCdz = CdzEntry(
                                                title = material.str("title").ifBlank { "ЦДЗ" },
                                                subject = homework.str("subjectName"),
                                                typeName = material.str("typeName"),
                                                entryId = entryId,
                                                materialId = material.str("uuid")
                                                    .ifBlank { material.str("materialId") },
                                                due = homework.str("dueDate"),
                                            )
                                        } else {
                                            openMaterial(material)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            if (attachments.isNotEmpty()) {
                item {
                    Panel("Файлы учителя") {
                        attachments.forEach { attachment ->
                            val name = attachment.str("name").ifBlank { "Файл" }
                            val url = attachment.str("url")
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("📄")
                                Text(
                                    name,
                                    modifier = Modifier.weight(1f).clickable(enabled = url.isNotBlank()) {
                                        if (!openExternal(url)) error = "Не удалось открыть файл"
                                    },
                                    color = if (url.isNotBlank()) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                                IconButton(
                                    onClick = {
                                        if (!openExternal(url)) error = "Не удалось открыть файл"
                                    },
                                    enabled = url.isNotBlank(),
                                ) {
                                    Text("⬇")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun MaterialCard(
    material: JSONObject,
    extended: JSONObject?,
    statusLoading: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCdz = material.bool("isCdz")
    val title = material.str("title")
        .ifBlank { extended?.str("title").orEmpty() }
        .ifBlank { material.str("typeName").ifBlank { "Материал" } }
    val typeName = extended?.str("typeName").orEmpty().ifBlank { material.str("typeName") }
    val partner = extended?.str("partnerName").orEmpty()
    val meta = listOf(partner, typeName).filter { it.isNotBlank() }.distinct().joinToString(" · ")
    val result = extended?.optJSONObject("result")
    val done = result?.optBoolean("done") == true

    Panel(modifier = modifier) {
        if (meta.isNotBlank()) {
            Text(
                meta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(title, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (isCdz) {
            val status = when {
                result != null -> MeshCdz.statusText(result)
                statusLoading -> "Проверяю статус…"
                else -> "Не выполнено"
            }
            Text(
                status,
                style = MaterialTheme.typography.labelSmall,
                color = if (done) MaterialTheme.colorScheme.tertiary else StatusPending,
            )
        }
        Button(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
            Text("Перейти")
        }
    }
}

internal val ATTACHMENT_TYPES = setOf("attachment", "attachments", "file", "files")
