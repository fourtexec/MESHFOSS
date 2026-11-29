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
import ru.mesh.foss.core.DateText
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.MarkDetail
import ru.mesh.foss.data.model.MarkFile

/** Детальная оценка: значение, время, история изменений и файлы. */
@Composable
fun MarkDetailScreen(
    client: MeshClient,
    personId: String?,
    markId: String,
    onBack: () -> Unit,
) {
    var detail by remember(markId) { mutableStateOf<MarkDetail?>(null) }
    var loading by remember(markId) { mutableStateOf(true) }
    var error by remember(markId) { mutableStateOf<String?>(null) }
    var reload by remember(markId) { mutableIntStateOf(0) }

    LaunchedEffect(markId, reload) {
        loading = true
        error = null
        try {
            detail = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                client.getMarkDetail(markId, personId)
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить оценку"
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
            OutlinedButton(onClick = onBack) { Text("← К оценкам") }
            Text("Оценка", style = MaterialTheme.typography.titleLarge)
        }

        when {
            loading -> LoadingBox("Загружаю оценку…")
            error != null -> ErrorBox(error!!) { reload++ }
            else -> {
                val data = detail
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Panel(data?.subjectName ?: "Оценка") {
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    data?.value.orEmpty().ifBlank { "—" },
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Column {
                                    Text("Вес: ${fmt(data?.weight)}")
                                    data?.controlFormName?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            data?.date?.takeIf { it.isNotBlank() }?.let {
                                LabeledValue("Дата урока", DateText.formatDate(it))
                            }
                            data?.createdAt?.takeIf { it.isNotBlank() }?.let {
                                LabeledValue("Выставлена", DateText.formatDateTime(it))
                            }
                            data?.updatedAt?.takeIf { it.isNotBlank() }?.let {
                                LabeledValue("Изменена", DateText.formatDateTime(it))
                            }
                            data?.activity?.lessonTopic?.takeIf { it.isNotBlank() }?.let {
                                LabeledValue("Тема", it)
                            }
                            data?.teacher?.let { teacher ->
                                val name = listOfNotNull(teacher.lastName, teacher.firstName, teacher.middleName)
                                    .joinToString(" ")
                                if (name.isNotBlank()) LabeledValue("Учитель", name)
                            }
                            data?.comment?.takeIf { it.isNotBlank() }?.let {
                                Text("Комментарий: $it")
                            }
                        }
                    }

                    val history = data?.history.orEmpty()
                    if (history.isNotEmpty()) {
                        item {
                            Panel("История изменений") {
                                history.forEach { entry ->
                                    val before = entry.before?.value.orEmpty().ifBlank { "—" }
                                    val after = entry.after?.value.orEmpty().ifBlank { "—" }
                                    Text(
                                        "$before → $after",
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    val whenChanged = entry.changeDate ?: entry.date
                                    if (!whenChanged.isNullOrBlank()) {
                                        Text(
                                            DateText.formatDateTime(whenChanged),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    entry.after?.controlFormName?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                            }
                        }
                    }

                    val teacherFiles = data?.resultFiles.orEmpty()
                    if (teacherFiles.isNotEmpty()) {
                        item { MarkFilesPanel("Файлы учителя", teacherFiles) }
                    }
                    val studentFiles = data?.studentWorkResultFiles.orEmpty()
                    if (studentFiles.isNotEmpty()) {
                        item { MarkFilesPanel("Работа ученика", studentFiles) }
                    }

                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun MarkFilesPanel(title: String, files: List<MarkFile>) {
    Panel(title) {
        files.forEach { file ->
            val url = file.fileUrl
            val name = file.type?.takeIf { it.isNotBlank() }
                ?: url?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                ?: "Файл"
            Text(
                "📎 $name",
                color = if (url.isNullOrBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = if (url.isNullOrBlank()) {
                    Modifier
                } else {
                    Modifier.clickable { openExternal(url) }
                },
            )
        }
    }
}
