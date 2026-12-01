package ru.mesh.foss.feature.services

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.mesh.foss.core.*
import ru.mesh.foss.data.SessionStore
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.ui.*

private enum class Section(val label: Words) {
    EVENTS(Words.EventFeed), VACATIONS(Words.Vacations), HEALTH(Words.MedicalRecords),
    EXAMS(Words.ExamResults), PREP(Words.ExamPrep), GRADEBOOK(Words.Gradebook), CLUBS(Words.Clubs), GIFTS(Words.StarsLabel), CARD(Words.CollegeCard), SKILLS(Words.SoftSkills)
}

internal fun serviceTitles() = Section.entries.map { it.name to it.label.text }

private data class Entry(val title: String?, val details: List<String?>, val link: String? = null)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SchoolServicesScreen(client: MeshClient, store: SessionStore, studentId: String?, personId: String?, child: org.json.JSONObject?, initial: String? = null) {
    var selected by rememberSaveable(initial) { mutableStateOf(Section.entries.firstOrNull { it.name == initial } ?: Section.EVENTS) }
    var date by rememberSaveable { mutableStateOf(MeshCore.today()) }
    var refresh by remember { mutableIntStateOf(0) }
    val lang = UiLanguage.code
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Section.entries.forEach { section ->
                val requester = remember { BringIntoViewRequester() }
                var placed by remember { mutableStateOf(false) }
                GlassFilterChip(selected == section, { selected = section }, { Text(section.label.text) },
                    Modifier.onPlaced { placed = true }.bringIntoViewRequester(requester))
                if (placed && selected == section) LaunchedEffect(section) { requester.bringIntoView() }
            }
        }
        if (selected == Section.HEALTH) {
            Text(listOf(MeshCore.addDays(date, -29), date).joinToString(" – ") { DateText.formatDate(it, UiLanguage.locale) })
            DaySelector(date, { date = MeshCore.addDays(date, -1) }, { date = MeshCore.addDays(date, 1) }, { date = it })
        }
        if (studentId.isNullOrBlank() || personId.isNullOrBlank()) {
            Text(Words.LoadingStudentProfile.text)
            return@Column
        }
        if (selected in setOf(Section.PREP, Section.GRADEBOOK, Section.CARD)) {
            key(client, studentId, personId, selected) {
                when (selected) {
                    Section.PREP -> ExamPrepScreen(client)
                    Section.GRADEBOOK -> GradebookScreen(client, studentId, personId,
                        child?.optLong("schoolId")?.takeIf { it > 0 } ?: child?.optLong("globalSchoolId")?.takeIf { it > 0 })
                    else -> CollegeCardScreen(client, studentId)
                }
            }
            return@Column
        }
        if (selected == Section.CLUBS || selected == Section.GIFTS) {
            key(client, studentId, personId, selected) {
                if (selected == Section.CLUBS) ClubsScreen(client, store, studentId)
                else StarsScreen(client, personId,
                    child?.optString("classUid")?.takeIf { it.isNotBlank() && it != "null" },
                    child?.optLong("globalSchoolId")?.takeIf { it > 0 } ?: child?.optLong("schoolId")?.takeIf { it > 0 },
                    child?.optString("className")?.takeWhile { it.isDigit() }?.toIntOrNull())
            }
            return@Column
        }
        if (selected == Section.SKILLS) {
            val school = child?.optLong("globalSchoolId")?.takeIf { it > 0 }
            val parallel = child?.optString("className")?.takeWhile { it.isDigit() }?.toIntOrNull()
            key(client, personId) { SoftSkillsScreen(client, personId, school, parallel) }
            return@Column
        }
        key(client, studentId, personId, selected, date, refresh, lang) {
            var rows by remember { mutableStateOf<List<Entry>?>(null) }
            var error by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) {
                try {
                    rows = withContext(Dispatchers.IO) {
                        when (selected) {
                            Section.SKILLS -> emptyList()
                            Section.EVENTS -> client.getEvents(studentId).sortedByDescending { it.date }.map { event ->
                                val category = when {
                                    event.type.orEmpty().contains("mark") -> Words.Grade.text
                                    event.type.orEmpty().contains("homework") -> Words.HomeworkLabel.text
                                    else -> Words.PortfolioEvents.text
                                }
                                Entry(listOfNotNull(event.subject, category).joinToString(" · "), listOf(
                                    event.date?.let { DateText.formatDateTime(it, UiLanguage.locale) },
                                    listOfNotNull(event.oldMark, event.newMark).joinToString(" → "),
                                    event.homework, event.form, event.markComment, event.lessonComment))
                            }
                            Section.VACATIONS -> client.getVacations(studentId).map {
                                Entry(it.name ?: Words.Vacations.text, listOf(listOfNotNull(it.begin, it.end)
                                    .joinToString(" – ") { day -> DateText.formatDate(day, UiLanguage.locale) }))
                            }
                            Section.HEALTH -> medicalIntervals(client.getMedicalRecords(studentId, personId, MeshCore.addDays(date, -29), date)).map {
                                val reason = when (it.type) {
                                    "SICK" -> Words.SickLeave.text
                                    "EXEMPT" -> Words.Exemption.text
                                    else -> Words.MedicalRecords.text
                                }
                                Entry(reason, listOf(listOf(it.from, it.to).distinct().joinToString(" – ") { day -> DateText.formatDate(day, UiLanguage.locale) }))
                            }
                            Section.EXAMS -> client.getExams(personId).map {
                                val result = it.details
                                Entry(it.subject, listOf(it.form, Words.TrialExam.text.takeIf { _ -> it.trial == true },
                                    it.date?.let { day -> DateText.formatDate(day, UiLanguage.locale) },
                                    it.grade?.let { value -> Words.Grade.text + " " + listOfNotNull(value, it.gradeBasis).joinToString("/") },
                                    it.score?.let { value -> Words.ExamPoints.text + " " + listOfNotNull(value, it.scoreBasis).joinToString("/") },
                                    it.threshold?.let { value -> Words.ExamThreshold.text + " " + value },
                                    it.percent?.let { value -> "$value%" }, Words.CreditPassed.text.takeIf { _ -> it.credit == 1 },
                                    result?.variant?.let { value -> Words.ExamVariant.text + " " + value },
                                    listOf("A" to result?.scoreA, "B" to result?.scoreB, "C" to result?.scoreC, "D" to result?.scoreD)
                                        .mapNotNull { (part, score) -> score?.let { value -> "$part · $value" } }.joinToString("    ")),
                                    studyWebLink(result?.url))
                            }
                            Section.CLUBS, Section.GIFTS -> emptyList()
                            Section.PREP, Section.CARD, Section.GRADEBOOK -> emptyList()
                        }.filter { !it.title.isNullOrBlank() || it.details.any { line -> !line.isNullOrBlank() } }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = MeshCore.describeError(e)
                }
            }
            when {
                error != null -> {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    GlassButton(onClick = { refresh++ }) { Text(Words.Retry.text) }
                }
                rows == null -> ExpressiveLoading()
                rows.isNullOrEmpty() -> Text(Words.NoData.text)
                else -> LazyColumn(contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(rows.orEmpty()) { row ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.title?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                                row.details.filterNotNull().filter { it.isNotBlank() }.forEach { Text(it) }
                                row.link?.let { link ->
                                    val uri = androidx.compose.ui.platform.LocalUriHandler.current
                                    var failed by remember(link) { mutableStateOf(false) }
                                    TextButton(onClick = { failed = runCatching { uri.openUri(link) }.isFailure }) { Text(Words.Open.text) }
                                    if (failed) Text(Words.CouldNotOpenLink.text)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
