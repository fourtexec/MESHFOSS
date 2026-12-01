@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.mesh.foss.feature.marks

import ru.mesh.foss.R
import ru.mesh.foss.core.*
import ru.mesh.foss.data.*
import ru.mesh.foss.data.model.MarkDetail
import ru.mesh.foss.ui.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@Composable
fun MarkDetailDialog(
    markId: String,
    personId: String?,
    client: MeshClient,
    store: SessionStore,
    onDismiss: () -> Unit
) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<MarkDetail?>(null) }

    LaunchedEffect(markId) {
        loading = true
        error = null
        detail = null
        try {
            val pid = personId?.takeIf { it.isNotBlank() } ?: store.personId
            detail = withContext(Dispatchers.IO) { client.getMarkDetail(markId, pid) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = MeshCore.describeError(e)
        } finally {
            if (isActive) loading = false
        }
    }

    AlertDialog(
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.dialogGlass(),
        containerColor = Color.Transparent,
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Words.Close.text) }
        },
        title = {
            Text(detail?.subjectName?.takeIf { it.isNotBlank() } ?: Words.Grade.text)
        },
        text = {
            if (loading) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ExpressiveLoading()
                }
            } else if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error)
            } else {
                detail?.let { MarkDetailBody(it) }
            }
        }
    )
}

@Composable
private fun MarkDetailBody(detail: MarkDetail) {
    val previouslyPoint = detail.history.orEmpty().any { change ->
        change.before?.let { it.isPoint == true || !it.pointDate.isNullOrBlank() || it.value?.endsWith('.') == true } == true
    }
    val raw = detail.value.orEmpty().trim()
    val point = markPoint(raw, detail.isPoint == true, detail.pointDate, detail.date ?: detail.createdAt, MeshCore.today(), previouslyPoint)
    val value = point.grade
    val markText = if (point.status == PointStatus.EXPIRED && value != null) formatMark(value) else raw.ifBlank { formatMark(value) }
    val weight = detail.weight ?: 1.0
    val teacherName = listOfNotNull(
        detail.teacher?.lastName,
        detail.teacher?.firstName,
        detail.teacher?.middleName
    ).filter { it.isNotBlank() }.joinToString(" ")
    val hasFiles = detail.resultFiles.orEmpty().isNotEmpty() ||
        detail.studentWorkResultFiles.orEmpty().isNotEmpty()
    val createdText = markDateTime(detail.createdAt)
    val updatedText = markDateTime(detail.updatedAt)

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MarksPlaque(markText, value, weight)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val controlForm = detail.controlFormName.orEmpty()
                if (controlForm.isNotBlank() && controlForm != "—") {
                    Text(controlForm, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
                val date = detail.date?.takeIf { it.isNotBlank() }
                    ?: detail.createdAt?.takeIf { it.isNotBlank() }
                if (!date.isNullOrBlank()) {
                    Text(
                        MeshCore.dateShort(date),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (hasFiles) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_attachment),
                    contentDescription = Words.Files.text,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when (point.status) {
            PointStatus.CORRECTED -> Text(stringResource(R.string.marks_point_corrected), color = MaterialTheme.colorScheme.primary)
            PointStatus.EXPIRED -> Text(stringResource(R.string.marks_point_expired), color = MaterialTheme.colorScheme.error)
            PointStatus.OPEN -> Text(point.deadline?.let { Words.Due(MeshCore.dateShort(it)) } ?: Words.ToCorrect.text,
                color = MaterialTheme.colorScheme.primary)
            PointStatus.NONE -> Unit
        }
        if (detail.isExam == true) Text(Words.Exam.text, style = MaterialTheme.typography.labelLarge)
        if (createdText.isNotBlank()) InfoRow(Words.MarkCreatedAt.text, createdText)
        if (markTimesDiffer(detail.createdAt, detail.updatedAt)) {
            InfoRow(Words.MarkUpdatedAt.text, updatedText)
        }

        // История и файлы — сразу под временем, а не после длинного комментария:
        // иначе в небольшом диалоге они остаются за нижней границей и кажется,
        // что их нет вовсе.
        MarkHistorySection(detail.history, detail.value)
        MarkFilesSection(detail)

        if (teacherName.isNotBlank()) InfoRow(Words.Teacher.text, teacherName)

        val topic = detail.activity?.lessonTopic
        if (!topic.isNullOrBlank()) InfoRow(Words.Topic.text, topic)

        val comment = detail.comment.orEmpty()
        if (comment.isNotBlank()) {
            Text(
                Words.Comment.text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(comment, style = MaterialTheme.typography.bodyMedium)
        }

        val classResults = detail.classResults
        if (classResults != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                Words.ClassResultsStudents(classResults.totalStudents ?: 0),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            // Сортировка по возрастанию оценки (2,3,4,5) — сервер отдаёт в произвольном порядке.
            val dist = classResults.marksDistributions.orEmpty().sortedBy {
                it.markValue?.five ?: Double.MAX_VALUE
            }
            dist.forEach { bucket ->
                val grade = bucket.markValue?.five
                val percent = bucket.percentageOfStudents ?: 0
                val count = bucket.numberOfStudents ?: 0
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        grade?.let(::formatMark) ?: "—",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(24.dp)
                    )
                    // M3E: «волосяной» индикатор — прогресс живёт волной.
                    // В Liquid — обычный линейный прогресс без M3E-декора.
                    val barProgress = { (percent / 100f).coerceIn(0f, 1f) }
                    val barModifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    if (LocalDesign.current == Design.LIQUID) {
                        LinearProgressIndicator(
                            progress = barProgress,
                            modifier = barModifier
                        )
                    } else {
                        LinearWavyProgressIndicator(
                            progress = barProgress,
                            modifier = barModifier
                        )
                    }
                    Text(
                        "$percent% ($count)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.39f)
        )
        Text(value, Modifier.weight(0.61f), style = MaterialTheme.typography.bodySmall)
    }
}
