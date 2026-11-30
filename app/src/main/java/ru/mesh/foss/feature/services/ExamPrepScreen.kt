package ru.mesh.foss.feature.services

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.*
import ru.mesh.foss.ui.*

@Composable
internal fun ExamPrepScreen(client: MeshClient) {
    var exam by remember { mutableStateOf<EgeOgeExamDTO?>(null) }
    var task by remember { mutableStateOf<EgeOgeTaskDTO?>(null) }
    val subject = exam
    val selected = task
    val back = { if (task != null) task = null else exam = null }
    BackHandler(subject != null, back)
    if (subject != null) {
        TextButton(onClick = back) { Text("‹ " + (if (selected == null) Words.ExamPrep.text else subject.examName)) }
    }
    key(subject?.examId, selected?.effectiveId) {
        when {
            subject == null -> StudyContent(client::getExamCatalog) { levels ->
                LazyColumn(contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current)) {
                    if (levels.all { it.exam.isNullOrEmpty() }) item { Text(Words.NoData.text) }
                    levels.forEach { level ->
                        level.levelName?.let { item { Text(it, style = MaterialTheme.typography.titleMedium) } }
                        items(level.exam.orEmpty().filter { it.examId > 0 }) { choice ->
                            TextButton(onClick = { exam = choice }) { Text(choice.examName) }
                        }
                    }
                }
            }
            selected == null -> StudyContent({
                try {
                    client.getExamSubject(subject.examId)
                } catch (error: MeshCore.MeshError) {
                    if (subject.tasks.isNullOrEmpty()) throw error
                    EgeOgeSubjectDetailDTO(tasks = subject.tasks)
                }
            }) { detail ->
                val tasks = detail.tasks.orEmpty().ifEmpty { subject.tasks.orEmpty() }.filter { it.effectiveId > 0 }
                LazyColumn(contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { Text(detail.examName ?: subject.examName, style = MaterialTheme.typography.titleLarge) }
                    if (tasks.isEmpty() && detail.materials.isNullOrEmpty()) item { Text(Words.NoData.text) }
                    items(tasks) { choice ->
                        StudyRow(choice.taskTitle(), listOf(choice.description)) {
                            TextButton(onClick = { task = choice }) { Text(Words.Open.text) }
                        }
                    }
                    items(detail.materials.orEmpty()) { ExamMaterial(client, it, Words.Material.text) }
                }
            }
            else -> StudyContent({ client.getExamMaterials(subject.examId, selected.effectiveId) }) { detail ->
                val materials = buildList {
                    detail.videoMaterials.orEmpty().forEach { add(Words.ExamVideo.text to it) }
                    detail.workbookMaterial?.let { add(Words.ExamWorkbook.text to it) }
                    detail.executionMaterial?.let { add(Words.ExamSolution.text to it) }
                    detail.testMaterials.orEmpty().forEach { add(Words.ExamTest.text to it) }
                }
                LazyColumn(contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { Text(detail.title ?: selected.taskTitle(), style = MaterialTheme.typography.titleLarge) }
                    if (materials.isEmpty()) item { Text(Words.NoData.text) }
                    items(materials) { (label, material) -> ExamMaterial(client, material, label) }
                }
            }
        }
    }
}

private fun EgeOgeTaskDTO.taskTitle(): String = title?.takeIf(String::isNotBlank)
    ?: name?.takeIf(String::isNotBlank) ?: listOfNotNull(Words.CdzTask.text, taskNumber?.toString() ?: number).joinToString(" ")

@Composable
private fun ExamMaterial(client: MeshClient, material: EgeOgeMaterialRefDTO, label: String) {
    val scope = rememberCoroutineScope()
    val handler = LocalUriHandler.current
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val direct = studyWebLink(material.url)
    StudyRow(material.title ?: material.name ?: label, listOf(label.takeIf { material.title != null || material.name != null })) {
        if (direct != null || material.effectiveId > 0) {
            TextButton(enabled = !busy, onClick = {
                busy = true
                error = null
                scope.launch {
                    try {
                        val link = direct ?: withContext(Dispatchers.IO) {
                            val preview = client.getExamPreview(material.materialType ?: material.type ?: "test", material.effectiveId)
                            studyWebLink(preview.url) ?: studyWebLink(preview.previewUrl)
                        }
                        if (link == null) error = Words.NoMaterialLinkReceived.text else handler.openUri(link)
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { error = Words.CouldNotOpenMaterial.text }
                    finally { busy = false }
                }
            }) { Text(Words.Open.text) }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}
