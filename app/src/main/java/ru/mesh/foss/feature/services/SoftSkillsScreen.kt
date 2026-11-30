package ru.mesh.foss.feature.services

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.core.Words
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.*
import ru.mesh.foss.ui.*

@Composable
internal fun SoftSkillsScreen(client: MeshClient, person: String, schoolId: Long?, parallel: Int?) {
    var years by remember { mutableStateOf(emptyList<Pair<Long, String>>()) }
    var year by remember { mutableStateOf<Long?>(null) }
    var periods by remember(year) { mutableStateOf(emptyList<SoftSkillsPeriodDTO>()) }
    var period by remember(year) { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(retry) {
        try {
            val data = withContext(Dispatchers.IO) { client.getAcademicYears() }
            val values = (0 until data.length()).mapNotNull { data.optJSONObject(it) }
            years = values.mapNotNull { item -> item.optString("id").toLongOrNull()?.let { it to item.optString("name") } }
            if (year == null) year = values.firstOrNull { it.optBoolean("currentYear") }?.optLong("id") ?: years.lastOrNull()?.first
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = MeshCore.describeError(e) }
    }
    LaunchedEffect(year, retry) {
        if (year == null) return@LaunchedEffect
        error = null
        try {
            periods = withContext(Dispatchers.IO) { client.getSkillsPeriods(person, year).periods.orEmpty() }
            if (period == null) period = (periods.firstOrNull { it.isCurrent } ?: periods.lastOrNull())?.periodId
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = MeshCore.describeError(e) }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        years.forEach { (id, title) -> GlassFilterChip(year == id, { year = id }, { Text(title) }) }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        periods.forEach { p ->
            GlassFilterChip(period == p.periodId, { period = p.periodId }, { Text(p.periodName ?: Words.Period.text) })
        }
    }
    error?.let { Text(it); TextButton(onClick = { retry++ }) { Text(Words.Retry.text) } }
    val id = period
    if (id != null) key(year, id) { SurveyPeriod(client, person, year, id, schoolId, parallel) }
    else if (error == null) Text(Words.NoData.text)
}

@Composable
private fun SurveyPeriod(client: MeshClient, person: String, year: Long?, period: Long, schoolId: Long?, parallel: Int?) {
    var teachers by remember { mutableStateOf(emptyList<SoftSkillsTeacherDTO>()) }
    var teacher by remember { mutableStateOf<SoftSkillsTeacherDTO?>(null) }
    var template by remember { mutableStateOf<SoftSkillsQuestionsAnswersResponseDTO?>(null) }
    var self by remember { mutableStateOf<SoftSkillsStudentSurveyResponseDTO?>(null) }
    var teacherRows by remember(teacher) { mutableStateOf(emptyMap<Long, String?>()) }
    var saved by remember { mutableStateOf(emptyMap<Long, Long>()) }
    var answers by remember { mutableStateOf(emptyMap<Long, Long>()) }
    var busy by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(reload) {
        ready = false
        error = null
        try {
            teachers = withContext(Dispatchers.IO) { client.getSkillsTeachers(person, year, period) }
            val school = schoolId ?: teachers.firstOrNull { it.organizationId > 0 }?.organizationId
            self = school?.let { withContext(Dispatchers.IO) { client.getSelfSurvey(person, year, period, it) } }
            template = withContext(Dispatchers.IO) { client.getSkillsQuestions(year, parallel) }
            saved = self?.studentResults.orEmpty().flatMap { it.questions.orEmpty() }.associate { it.questionId to it.answerId }
            answers = saved
            ready = school != null
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = MeshCore.describeError(e) }
    }
    LaunchedEffect(teacher, reload) {
        val who = teacher ?: return@LaunchedEffect
        try {
            val survey = withContext(Dispatchers.IO) { client.getTeacherSurvey(person, year, period, who.organizationId, who.staffId) }
            teacherRows = survey?.teacherResults.orEmpty().flatMap { it.questions.orEmpty() }.associate { it.questionId to it.answer }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = MeshCore.describeError(e) }
    }
    fun submit(delete: Boolean) {
        if (busy || !ready || client.previewMode) return
        val surveyId = self?.surveyId
        val changes = answers.filter { (id, value) -> saved[id] != value }.map { SoftSkillsAnswerInputDTO(it.key, it.value) }
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (delete && surveyId != null) client.deleteSelfSurvey(year, surveyId)
                    else if (!delete) client.saveSelfSurvey(year, SoftSkillsSaveSurveyRequestDTO(person, period, changes))
                }
                ready = false
                reload++
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = MeshCore.describeError(e) }
            finally { busy = false }
        }
    }
    val groups = template?.questionGroups.orEmpty()
    val questions = groups.flatMap { it.questions.orEmpty() }
    LazyColumn(contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassFilterChip(teacher == null, { teacher = null }, { Text(Words.SelfAssessment.text) })
                teachers.forEach { who ->
                    GlassFilterChip(teacher == who, { teacher = who }, { Text(who.teacherFio ?: Words.Teacher.text) })
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error); TextButton(onClick = { reload++ }) { Text(Words.Retry.text) } }
        }
        for (group in groups) {
            item { group.questionGroupName?.let { Text(it, style = MaterialTheme.typography.titleMedium) } }
            items(group.questions.orEmpty()) { question ->
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(question.question.orEmpty())
                        if (teacher != null) Text(teacherRows[question.questionId] ?: "—")
                        else {
                            var menu by remember { mutableStateOf(false) }
                            val options = template?.answers.orEmpty()
                            Box {
                                TextButton(onClick = { menu = true }, enabled = ready && !busy && !client.previewMode) {
                                    Text(options.firstOrNull { it.answerId == answers[question.questionId] }?.answer ?: Words.SelfAssessment.text)
                                }
                                DropdownMenu(menu, { menu = false }) {
                                    options.forEach { option ->
                                        DropdownMenuItem(text = { Text(option.answer.orEmpty()) }, onClick = {
                                            answers = answers + (question.questionId to option.answerId)
                                            menu = false
                                        })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (teacher == null && !client.previewMode) item {
            GlassButton(onClick = { submit(false) }, enabled = ready && !busy && answers != saved &&
                questions.all { it.questionId in answers }) { Text(Words.Save.text) }
            if (self?.surveyId != null) TextButton(onClick = { confirmDelete = true }, enabled = ready && !busy) {
                Text(Words.DeleteSurvey.text)
            }
        }
        if (groups.isEmpty() && error == null) item { Text(Words.NoData.text) }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false },
        title = { Text(Words.DeleteSurvey.text) },
        confirmButton = { TextButton(onClick = { confirmDelete = false; submit(true) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(Words.Cancel.text) } })
}
