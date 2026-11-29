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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.mesh.foss.core.portfolio.PortfolioText
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.PortfolioAverageMark
import ru.mesh.foss.data.model.PortfolioContext
import ru.mesh.foss.data.model.PortfolioDiagnosticYear
import ru.mesh.foss.data.model.PortfolioEvent
import ru.mesh.foss.data.model.PortfolioFinalYear
import ru.mesh.foss.data.model.PortfolioReward

/** Портфолио: средний балл, итоговые оценки, события, награды, диагностики. */
@Composable
fun PortfolioScreen(client: MeshClient, personId: String?) {
    if (personId.isNullOrBlank()) {
        EmptyState("Портфолио доступно после выбора ученика")
        return
    }
    val id = personId

    var context by remember { mutableStateOf<PortfolioContext?>(null) }
    var average by remember { mutableStateOf<PortfolioAverageMark?>(null) }
    var finals by remember { mutableStateOf<List<PortfolioFinalYear>>(emptyList()) }
    var events by remember { mutableStateOf<List<PortfolioEvent>>(emptyList()) }
    var rewards by remember { mutableStateOf<List<PortfolioReward>>(emptyList()) }
    var diagnostics by remember { mutableStateOf<List<PortfolioDiagnosticYear>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(id, reload) {
        loading = true
        error = null
        try {
            withContext(Dispatchers.IO) {
                context = runCatching { client.getPortfolioContext() }.getOrNull()
                average = runCatching { client.getPortfolioAverageMark(id) }.getOrNull()
                finals = runCatching { client.getPortfolioFinalMarks(id) }.getOrDefault(emptyList())
                events = runCatching { client.getPortfolioEvents(id) }.getOrDefault(emptyList())
                rewards = runCatching { client.getPortfolioRewards(id) }.getOrDefault(emptyList())
                diagnostics = runCatching { client.getPortfolioDiagnostics(id) }.getOrDefault(emptyList())
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить портфолио"
        } finally {
            loading = false
        }
    }

    when {
        loading -> LoadingBox("Загружаю портфолио…")
        error != null -> ErrorBox(error!!) { reload++ }
        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { SectionHeader("Портфолио") }

            context?.personMeshInfo?.let { info ->
                item {
                    Panel("Ученик") {
                        if (info.displayName.isNotBlank()) {
                            Text(info.displayName, style = MaterialTheme.typography.titleMedium)
                        }
                        info.displayClass?.let { Text("Класс: $it") }
                        info.schoolName?.takeIf { it.isNotBlank() }?.let {
                            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            average?.let { mark ->
                item {
                    Panel("Средний балл") {
                        Text(
                            PortfolioText.number(mark.averageMarkFive),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        mark.subjectsRank.orEmpty().take(8).forEach { subject ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(subject.subjectName.orEmpty(), modifier = Modifier.weight(1f))
                                Text(PortfolioText.number(subject.averageMarkFiveSubject))
                            }
                        }
                    }
                }
            }

            if (finals.isNotEmpty()) {
                item {
                    Panel("Итоговые оценки") {
                        finals.forEach { year ->
                            Text(
                                year.yearTitle.orEmpty(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            year.subjects.orEmpty().forEach { subject ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(subject.name.orEmpty(), modifier = Modifier.weight(1f))
                                    Text(
                                        subject.yearValue
                                            ?: subject.yearFivePointValue?.toString()
                                            ?: "—",
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (events.isNotEmpty()) {
                item {
                    Panel("События") {
                        events.forEach { event ->
                            Text(
                                event.name.orEmpty().ifBlank { "Событие" },
                                fontWeight = FontWeight.SemiBold,
                            )
                            val meta = listOfNotNull(
                                PortfolioText.date(event.startDate).takeIf { it != "—" },
                                PortfolioText.subjectNames(event.subjects).takeIf { it.isNotBlank() },
                                event.participationStatus?.value,
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            PortfolioText.score(event.result, event.maxScore)?.let {
                                Text("Результат: $it", color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }

            if (rewards.isNotEmpty()) {
                item {
                    Panel("Награды") {
                        rewards.forEach { reward ->
                            Text(
                                reward.name.orEmpty().ifBlank { "Награда" },
                                fontWeight = FontWeight.SemiBold,
                            )
                            val meta = listOfNotNull(
                                PortfolioText.date(reward.date).takeIf { it != "—" },
                                reward.rewardType?.value,
                                reward.levelReward?.value,
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }

            if (diagnostics.isNotEmpty()) {
                item {
                    Panel("Диагностики") {
                        diagnostics.forEach { year ->
                            Text(
                                year.learningYear.orEmpty(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            year.diagnostics?.bestResult?.let { best ->
                                best.bestResultPercent?.let {
                                    Text("Лучший результат: ${PortfolioText.percent(it)}")
                                }
                            }
                            year.diagnostics?.diagnostic.orEmpty().forEach { diagnostic ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(diagnostic.subject ?: diagnostic.name.orEmpty())
                                        diagnostic.eventDate?.let {
                                            Text(
                                                PortfolioText.date(it),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Text(PortfolioText.percent(diagnostic.percentResult))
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
