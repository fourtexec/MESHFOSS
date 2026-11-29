@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package ru.mesh.foss.linux

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.mesh.foss.core.olympiads.OlympiadFilters
import ru.mesh.foss.core.olympiads.OlympiadText
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.OlympiadDetail
import ru.mesh.foss.data.model.OlympiadDictionaries
import ru.mesh.foss.data.model.OlympiadOverviewItem
import ru.mesh.foss.data.model.OlympiadOverviewResponse
import ru.mesh.foss.data.model.OlympiadParticipant
import ru.mesh.foss.data.model.OlympiadResult

/** Раздел «Олимпиады»: список, фильтры, карточка с результатом (Retrofit + Gson). */
@Composable
fun OlympiadsScreen(client: MeshClient, store: LinuxSessionStore) {
    var mine by remember { mutableStateOf(true) }
    var search by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf(OlympiadFilters()) }
    var page by remember { mutableIntStateOf(0) }
    var reload by remember { mutableIntStateOf(0) }

    var dicts by remember { mutableStateOf<OlympiadDictionaries?>(null) }
    var response by remember { mutableStateOf<OlympiadOverviewResponse?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<String?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    var resultLink by remember { mutableStateOf<Pair<String, String>?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        dicts = runCatching {
            withContext(Dispatchers.IO) { client.getOlympiadDictionaries() }
        }.getOrNull()
    }

    LaunchedEffect(mine, filters, page, reload) {
        loading = true
        error = null
        try {
            response = withContext(Dispatchers.IO) {
                client.getOlympiadOverview(
                    showParticipantContests = mine,
                    searchString = search,
                    page = page,
                    size = 20,
                    subjectIds = filters.subjectIds.toList(),
                    stageCodes = filters.stageCodes.toList(),
                    parallelIds = filters.parallelIds.toList(),
                    years = filters.years.toList().ifEmpty { null },
                    includeCurrent = filters.includeCurrent,
                    includeFuture = filters.includeFuture,
                    includeCompleted = filters.includeCompleted,
                )
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить олимпиады"
        } finally {
            loading = false
        }
    }

    val attempt = resultLink
    if (attempt != null) {
        OlympiadResultScreen(
            store = store,
            title = attempt.first,
            link = attempt.second,
            onBack = { resultLink = null },
        )
        return
    }

    val contest = selected
    if (contest != null) {
        OlympiadDetailScreen(
            client = client,
            contestId = contest,
            dicts = dicts,
            onBack = { selected = null },
            onOpenResult = { title, link -> resultLink = title to link },
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Chip("Мои олимпиады", selected = mine) { mine = true; page = 0 }
            Chip("Все олимпиады", selected = !mine) { mine = false; page = 0 }
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Поиск") },
            )
            OutlinedButton(onClick = { page = 0; reload++ }) { Text("Найти") }
        }

        val dictionary = dicts
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp),
        ) {
            OutlinedButton(onClick = { showFilters = !showFilters }) {
                Text(
                    if (filters.hasActive) "Фильтры · ${filters.activeCount}" else "Фильтры"
                )
            }
            if (filters.hasActive) {
                OutlinedButton(onClick = {
                    filters = OlympiadFilters(years = emptySet())
                    page = 0
                }) { Text("Сбросить") }
            }
        }

        if (showFilters && dictionary != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                dictionary.subjects.forEach { subject ->
                    val id = subject.id.orEmpty()
                    if (id.isNotBlank()) {
                        Chip(subject.label.orEmpty(), selected = id in filters.subjectIds) {
                            filters = filters.copy(
                                subjectIds = filters.subjectIds.toggle(id)
                            )
                            page = 0
                        }
                    }
                }
                dictionary.stages.forEach { stage ->
                    val id = stage.id.orEmpty()
                    if (id.isNotBlank()) {
                        Chip(stage.label.orEmpty(), selected = id in filters.stageCodes) {
                            filters = filters.copy(stageCodes = filters.stageCodes.toggle(id))
                            page = 0
                        }
                    }
                }
                dictionary.years.forEach { year ->
                    Chip("$year", selected = year in filters.years) {
                        filters = filters.copy(years = filters.years.toggle(year))
                        page = 0
                    }
                }
            }
        }

        when {
            loading -> LoadingBox("Загружаю олимпиады…")
            error != null -> ErrorBox(error!!) { reload++ }
            response?.items.isNullOrEmpty() -> EmptyState("Олимпиад не найдено")
            else -> {
                val data = response!!
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(data.items) { item ->
                        OlympiadRow(item, dicts) {
                            item.resolvedContestId?.let { selected = it }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(onClick = { page-- }, enabled = page > 0) { Text("‹ Назад") }
                    Text(
                        "Страница ${page + 1} · всего ${data.total}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = { page++ },
                        enabled = data.items.size >= 20,
                    ) { Text("Вперёд ›") }
                }
            }
        }
    }
}

@Composable
private fun OlympiadRow(
    item: OlympiadOverviewItem,
    dicts: OlympiadDictionaries?,
    onClick: () -> Unit,
) {
    Panel(onClick = onClick) {
        Text(
            item.contestName.orEmpty().ifBlank { "Олимпиада" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        val subjects = dicts?.subjectNames(item.subjectIds).orEmpty()
        val parallels = dicts?.parallelNames(item.parallelIds).orEmpty()
        val meta = listOf(subjects, parallels, dicts?.stageName(item.stageCode).orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val dates = listOfNotNull(item.startAt, item.finishAt)
            .map { OlympiadText.formatDate(it) }
            .distinct()
            .joinToString(" — ")
        if (dates.isNotBlank()) {
            Text(dates, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun OlympiadDetailScreen(
    client: MeshClient,
    contestId: String,
    dicts: OlympiadDictionaries?,
    onBack: () -> Unit,
    onOpenResult: (String, String) -> Unit,
) {
    var detail by remember(contestId) { mutableStateOf<OlympiadDetail?>(null) }
    var result by remember(contestId) { mutableStateOf<OlympiadResult?>(null) }
    var participant by remember(contestId) { mutableStateOf<OlympiadParticipant?>(null) }
    var loading by remember(contestId) { mutableStateOf(true) }
    var error by remember(contestId) { mutableStateOf<String?>(null) }
    var reload by remember(contestId) { mutableIntStateOf(0) }
    var opening by remember(contestId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(contestId, reload) {
        loading = true
        error = null
        try {
            withContext(Dispatchers.IO) {
                detail = client.getOlympiadDetail(contestId)
                result = runCatching { client.getOlympiadResult(contestId) }.getOrNull()
                participant = runCatching { client.getOlympiadParticipant(contestId) }.getOrNull()
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить олимпиаду"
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
            OutlinedButton(onClick = onBack) { Text("← К олимпиадам") }
            if (loading) LinearProgressIndicator(Modifier.widthIn(max = 160.dp))
        }

        when {
            loading -> LoadingBox("Загружаю олимпиаду…")
            error != null -> ErrorBox(error!!) { reload++ }
            else -> {
                val data = detail
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Panel(data?.contestName ?: "Олимпиада") {
                            val subjects = dicts?.subjectNames(data?.commonInfo?.subjectIds).orEmpty()
                            val parallels = dicts?.parallelNames(data?.participationInfo?.parallelIds).orEmpty()
                            val stage = dicts?.stageName(data?.commonInfo?.stageCode).orEmpty()
                            listOf(subjects, parallels, stage).filter { it.isNotBlank() }.forEach {
                                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            val dates = listOfNotNull(
                                data?.participationInfo?.startAt,
                                data?.participationInfo?.finishAt,
                            ).map { OlympiadText.formatDateTime(it) }.joinToString(" — ")
                            if (dates.isNotBlank()) Text(dates)
                            data?.effectiveStatus?.takeIf { it.isNotBlank() }?.let {
                                Text("Статус: $it", style = MaterialTheme.typography.bodySmall)
                            }
                            participant?.passingState?.takeIf { it.isNotBlank() }?.let {
                                Text("Участие: $it", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    val description = OlympiadText.plainDescription(
                        data?.additionalInfo?.contestDescription
                    )
                    if (description.isNotBlank()) {
                        item { Panel("Описание") { Text(description) } }
                    }

                    val model = result?.resultModel
                    if (result?.hasResult == true && model != null) {
                        item {
                            Panel("Результат") {
                                model.score?.let { score ->
                                    val total = score.markScale ?: score.totalCount?.toDouble()
                                    Text(
                                        "Баллы: ${fmt(score.mark)}" + (total?.let { " из ${fmt(it)}" } ?: ""),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    if (score.passedCount != null || score.totalCount != null) {
                                        Text(
                                            "Задания: ${score.passedCount ?: 0} из ${score.totalCount ?: 0}",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                model.reward?.label?.takeIf { it.isNotBlank() }?.let {
                                    Text("Награда: $it", color = MaterialTheme.colorScheme.tertiary)
                                }
                                model.participationStatus?.name?.takeIf { it.isNotBlank() }?.let {
                                    Text(it)
                                }
                                model.detailsUrl?.takeIf { it.isNotBlank() }?.let { url ->
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                opening = true
                                                val link = withContext(Dispatchers.IO) {
                                                    runCatching { client.getOlympiadDetailsLink(url) }.getOrNull()
                                                }
                                                opening = false
                                                if (link != null) {
                                                    onOpenResult(data?.contestName ?: "Олимпиада", link)
                                                } else if (!openExternal(url)) {
                                                    error = "Не удалось открыть результат"
                                                }
                                            }
                                        },
                                        enabled = !opening,
                                    ) {
                                        Text(if (opening) "Открываю…" else "Открыть результат ↗")
                                    }
                                }
                            }
                        }
                    }

                    if (!data?.prevContestStages.isNullOrEmpty()) {
                        item {
                            Panel("Прошлые этапы") {
                                data!!.prevContestStages.forEach { stage ->
                                    Text(stage.title.orEmpty().ifBlank { "Этап" })
                                    stage.rewards.mapNotNull { it.label }.forEach {
                                        Text("Награда: $it", color = MaterialTheme.colorScheme.tertiary)
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}

private fun <T> Set<T>.toggle(value: T): Set<T> =
    if (value in this) this - value else this + value
