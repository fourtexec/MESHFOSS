package ru.mesh.foss.feature.portfolio

import android.webkit.MimeTypeMap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.*
import ru.mesh.foss.feature.services.StudyContent
import ru.mesh.foss.feature.services.StudyExport

@Composable
internal fun PortfolioDetailLink(client: MeshClient, person: String, id: Long, entity: String, title: String?,
    description: String?, files: List<PortfolioFileRefDTO>, stages: List<OlympiadResultDTO> = emptyList()) {
    key(client, person, entity, id) {
        var show by remember { mutableStateOf(false) }
        TextButton(onClick = { show = true }) { Text(Words.OlympiadDetails.text) }
        if (show) AlertDialog(onDismissRequest = { show = false },
            title = { Text(title ?: Words.PortfolioEvents.text) }, confirmButton = {
                TextButton(onClick = { show = false }) { Text(Words.Close.text) }
            }, text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    description?.takeIf(String::isNotBlank)?.let { Text(it) }
                    PortfolioFiles(client, person, files)
                    PortfolioStages(stages)
                    StudyContent({ listOfNotNull(client.getPortfolioDetails(entity, id)) }) { details ->
                        details.firstOrNull()?.let { item ->
                            listOf(item.description?.takeUnless { it == description }, item.entityName, item.rewardNumber,
                                item.eventNumber, item.date, item.startDate, item.endDate, item.organizators,
                                item.location, item.stageEvent, item.stageStartDate, item.stageEndDate,
                                item.actionStage, item.actionDate, item.participantNumber, item.subcategory,
                                item.level, item.levelOlympiad, item.disciplines, item.format, item.profile, item.result,
                                item.source?.value).filterNotNull().filter(String::isNotBlank).distinct().forEach { Text(it) }
                            PortfolioStages(item.olympiadResult.orEmpty() - stages.toSet())
                            val seen = files.filter { it.deleted != true }.map { it.id }.toSet()
                            PortfolioFiles(client, person, item.fileReferences.orEmpty().filterNot { it.id in seen })
                        }
                    }
                }
            })
    }
}

@Composable
private fun PortfolioStages(stages: List<OlympiadResultDTO>) {
    stages.forEach { stage ->
        val score = listOfNotNull(stage.contestScore, stage.maxContestScore).joinToString("/")
        Text(listOfNotNull(stage.nameContest, score.takeIf { it.isNotEmpty() }).joinToString(" · "))
    }
}

@Composable
private fun PortfolioFiles(client: MeshClient, person: String, files: List<PortfolioFileRefDTO>) {
    files.filter { it.id > 0 && it.deleted != true }.distinctBy { it.id }.forEach { file ->
        key(file.id) {
            val name = file.name.substringAfterLast('/').substringAfterLast('\\').ifBlank { "document.pdf" }
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.').lowercase())
            StudyExport(name, mime ?: "application/octet-stream", Words.Download.text + " · " + name) {
                client.getPortfolioAttachment(person, file.id)
            }
        }
    }
}

@Composable
internal fun PortfolioDiagnosticRanks(client: MeshClient, person: String) {
    key(client, person) {
        var show by remember { mutableStateOf(false) }
        TextButton(onClick = { show = !show }) { Text(Words.DiagnosticRank.text) }
        if (show) StudyContent({ client.getDiagnosticRank(person) }) { years ->
            if (years.all { it.independentDiagnosticRating.isNullOrEmpty() }) Text(Words.NoData.text)
            years.forEach { year ->
                year.learningYear?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                year.independentDiagnosticRating.orEmpty().forEach { work ->
                    work.subject?.let { Text(it) }
                    listOf(Words.Class to work.ratingClass, Words.School to work.ratingSchool, Words.RankingRegion to work.ratingRegion)
                        .forEach { (label, rating) ->
                            if (rating != null) {
                                val value = listOfNotNull(rating.studentPlace?.let { "#$it" },
                                    rating.studentResult?.let { "$it%" }, rating.studentLevel,
                                    rating.studentResultMarkValue?.let { Words.Grade.text + " " + it }).joinToString(" · ")
                                if (value.isNotBlank()) Text(label.text + " · " + value)
                            }
                        }
                }
            }
        }
    }
}
