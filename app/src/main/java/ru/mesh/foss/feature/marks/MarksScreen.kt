@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.mesh.foss.feature.marks

import ru.mesh.foss.feature.settings.LocalDiaryRefresh
import ru.mesh.foss.core.*
import ru.mesh.foss.data.*
import ru.mesh.foss.ui.*
import ru.mesh.foss.R

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * «Оценки» объединяют три режима:
 *  - по дате — все оценки за последние 30 дней, сгруппированные по дням;
 *  - по предмету — список предметов из `/subject_marks`, по нажатию открывается
 *    список оценок конкретного предмета;
 *  - итоговые — таблица четвертей и годовой по предметам с выбором учебного года.
 *
 * Графики (распределение оценок и динамика по неделям) показываются в режимах
 * «по дате» и в карточке предмета.
 */
@Composable
fun MarksScreen(
    store: SessionStore,
    client: MeshClient,
    studentId: String?,
    personId: String? = null,
    subjectId: String? = null,
    gradeLevel: Int? = null,
    onOpenSubject: (String, String) -> Unit = { _, _ -> }
) {
    var mode by remember { mutableStateOf("date") }
    var loading by remember { mutableStateOf(false) }
    // Обновление свайпом: старый список остаётся на экране под индикатором.
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var marks by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loadedFrom by remember { mutableStateOf(MeshCore.addDays(MeshCore.today(), -30)) }
    var loadedTo by remember { mutableStateOf(MeshCore.today()) }
    var loadingOlder by remember { mutableStateOf(false) }
    var noMoreOlder by remember { mutableStateOf(false) }
    var subjects by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    val prefs = store.diary
    var weighted by remember(store) { mutableStateOf(prefs.weighted) }
    fun chooseWeight(value: Boolean) { weighted = value; prefs.weighted = value }
    var termMode by remember(store) { mutableStateOf(prefs.terms) }
    var selection by remember(store) { mutableStateOf(prefs.selectedPeriod) }
    var schoolTerms by remember(client, studentId) { mutableStateOf<List<DiaryPeriod>>(emptyList()) }
    LaunchedEffect(client, studentId) {
        if (!studentId.isNullOrBlank()) try {
            schoolTerms = withContext(Dispatchers.IO) { client.getSchoolTerms(studentId) }
                .filter { it.vacation != true }.mapNotNull { term ->
                    if (term.name.isNullOrBlank() || term.begin.isNullOrBlank() || term.end.isNullOrBlank()) null
                    else DiaryPeriod(term.name, MeshCore.toIso(term.begin), MeshCore.toIso(term.end))
                }
        } catch (cancel: CancellationException) { throw cancel }
          catch (_: Exception) { schoolTerms = emptyList() }
    }
    val termOptions = remember(subjects, schoolTerms, termMode, gradeLevel, UiLanguage.code) {
        val periods = subjects.flatMap { subject ->
            subject.periods().map { DiaryPeriod(it.optString("title"), it.optString("start").takeIf(String::isNotBlank)?.let(MeshCore::toIso).orEmpty(),
                it.optString("end").takeIf(String::isNotBlank)?.let(MeshCore::toIso).orEmpty()) }
        }
        termMode.periods(periods, schoolTerms, MeshCore.today(), gradeLevel)
    }
    val activeTerm = if (mode == "date" && subjectId == null && selection == null) null
        else selectedDiaryPeriod(termOptions, selection, MeshCore.today())
    var retryKey by remember { mutableStateOf(0) }
    var selectedMarkId by remember { mutableStateOf<String?>(null) }

    // Итоговые оценки и учебные годы.
    var academicYears by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var selectedYearId by remember { mutableStateOf<String?>(null) }
    var finalMarks by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var finalLoading by remember { mutableStateOf(false) }
    var finalError by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val effectivePersonId = personId?.takeIf { it.isNotBlank() } ?: store.personId

    // Индикатор свайпа относится к текущему режиму и не должен переезжать
    // на другой экран при переключении вкладки.
    LaunchedEffect(mode, subjectId) { refreshing = false }

    fun loadOlderMarks() {
        val sid = studentId ?: return
        if (loadingOlder || noMoreOlder) return
        loadingOlder = true
        scope.launch {
            try {
                val newTo = MeshCore.addDays(loadedFrom, -1)
                val newFrom = MeshCore.addDays(newTo, -30)
                val cached = store.loadMarksRange(newFrom, newTo)
                val fetched = cached ?: withContext(Dispatchers.IO) {
                    client.getMarks(sid, newFrom, newTo)
                }
                if (cached == null) store.saveMarksRange(newFrom, newTo, fetched)
                if (fetched.isEmpty()) {
                    noMoreOlder = true
                } else {
                    val existingIds = marks.map { it.optString("id") }.toSet()
                    val newMarks = fetched.filter { it.optString("id") !in existingIds }
                    marks = (marks + newMarks).sortedByDescending { it.optString("date") }
                    loadedFrom = newFrom
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = MeshCore.describeError(e)
            } finally {
                if (isActive) loadingOlder = false
            }
        }
    }

    LaunchedEffect(studentId, mode, subjectId, retryKey, LocalDiaryRefresh.current) {
        if (studentId.isNullOrBlank()) {
            loading = false
            refreshing = false
            return@LaunchedEffect
        }
        // «Итоговые» грузятся своим эффектом (итоги + выбор года).
        if (subjectId == null && mode == "final") return@LaunchedEffect
        loading = true
        error = null
        try {
            if (subjectId != null || mode == "subject" || mode == "points") {
                subjects = withContext(Dispatchers.IO) {
                    client.getSubjectMarksDetailed(studentId).toObjectList()
                }
            } else {
                val recentFrom = activeTerm?.from ?: MeshCore.addDays(MeshCore.today(), -30)
                val recentTo = activeTerm?.to ?: MeshCore.today()
                marks = withContext(Dispatchers.IO) {
                    client.getMarks(studentId, recentFrom, recentTo)
                }.sortedByDescending { it.optString("date") }
                loadedFrom = recentFrom
                loadedTo = recentTo
                loadingOlder = false
                noMoreOlder = activeTerm != null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = MeshCore.describeError(e)
        } finally {
            if (isActive) {
                loading = false
                refreshing = false
            }
        }
    }

    // Учебные годы грузим один раз; по умолчанию — текущий.
    LaunchedEffect(studentId) {
        if (studentId.isNullOrBlank()) return@LaunchedEffect
        try {
            val years = withContext(Dispatchers.IO) { client.getAcademicYears().toObjectList() }
            academicYears = years
            if (selectedYearId == null) {
                val current = years.firstOrNull { it.optBoolean("currentYear") }
                    ?: years.maxByOrNull { it.optString("beginDate") }
                selectedYearId = current?.optString("id")?.takeIf { it.isNotBlank() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            finalError = MeshCore.describeError(e)
        }
    }

    // Итоговые оценки перезагружаем при смене года или свайпе.
    LaunchedEffect(studentId, effectivePersonId, selectedYearId, retryKey, mode, LocalDiaryRefresh.current) {
        if (mode != "final") return@LaunchedEffect
        val yearId = selectedYearId
        if (studentId.isNullOrBlank() || effectivePersonId.isNullOrBlank() || yearId.isNullOrBlank()) {
            refreshing = false
            return@LaunchedEffect
        }
        finalLoading = true
        finalError = null
        try {
            val selected = academicYears.firstOrNull { it.optString("id") == yearId }
            val yearOnly = selected != null && !selected.optBoolean("currentYear")
            finalMarks = withContext(Dispatchers.IO) {
                client.getFinalMarks(
                    personId = effectivePersonId,
                    studentId = studentId,
                    academicYearId = yearId,
                    yearOnly = yearOnly
                ).toObjectList()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            finalError = MeshCore.describeError(e)
        } finally {
            if (isActive) {
                finalLoading = false
                refreshing = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (subjectId == null) {
            if (LocalDesign.current == Design.LIQUID) {
                LiquidSegmentedTabs(
                    options = listOf(
                        "date" to Words.ByDate.text,
                        "subject" to Words.BySubject.text,
                        "points" to Words.ToCorrect.text,
                        "final" to Words.FinalGrades.text
                    ),
                    selected = mode,
                    onSelect = { mode = it },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // M3E: connected-группа переключателей — выделенный сегмент меняет и форму, и цвет.
                // customItem вместо toggleableItem: подпись измеряется один раз в покое и
                // фиксируется через requiredWidth. Иначе анимация enlarge-on-press при нажатии
                // сжимает соседние сегменты, текст переносится на лишнюю строку и всё дёргается.
                ButtonGroup(
                    overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(it) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            ToggleButton(
                                checked = mode == "date",
                                onCheckedChange = { mode = "date" },
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .animateWidth(interactionSource)
                                    .weight(1f)
                            ) {
                                StableGroupLabel(Words.ByDate.text)
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(Words.ByDate.text) },
                                onClick = {
                                    mode = "date"
                                    state.dismiss()
                                }
                            )
                        }
                    )
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            ToggleButton(
                                checked = mode == "subject",
                                onCheckedChange = { mode = "subject" },
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .animateWidth(interactionSource)
                                    .weight(1f)
                            ) {
                                StableGroupLabel(Words.BySubject.text)
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(Words.BySubject.text) },
                                onClick = {
                                    mode = "subject"
                                    state.dismiss()
                                }
                            )
                        }
                    )
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            ToggleButton(
                                checked = mode == "points",
                                onCheckedChange = { mode = "points" },
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .animateWidth(interactionSource)
                                    .weight(1f)
                            ) {
                                StableGroupLabel(Words.ToCorrect.text)
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(Words.ToCorrect.text) },
                                onClick = {
                                    mode = "points"
                                    state.dismiss()
                                }
                            )
                        }
                    )
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            ToggleButton(
                                checked = mode == "final",
                                onCheckedChange = { mode = "final" },
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .animateWidth(interactionSource)
                                    .weight(1f)
                            ) {
                                StableGroupLabel(Words.FinalGrades.text)
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(Words.FinalGrades.text) },
                                onClick = {
                                    mode = "final"
                                    state.dismiss()
                                }
                            )
                        }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        if (subjectId != null || mode != "final") {
            var choosingKind by remember { mutableStateOf(false) }
            var choosingTerm by remember { mutableStateOf(false) }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GlassFilterChip(weighted, { chooseWeight(!weighted) }, { Text(Words.UseWeights.text) })
                Box {
                    TextButton({ choosingKind = true }) { Text(termMode.label.text) }
                    DropdownMenu(choosingKind, { choosingKind = false }) {
                        DiaryTermMode.entries.forEach { kind ->
                            DropdownMenuItem({ Text(kind.label.text) }, { termMode = kind; prefs.terms = kind; selection = "current"; prefs.selectedPeriod = selection; choosingKind = false })
                        }
                    }
                }
                Box {
                    TextButton({ choosingTerm = true }) { Text(activeTerm?.title ?: Words.AllItems.text) }
                    DropdownMenu(choosingTerm, { choosingTerm = false }) {
                        DropdownMenuItem({ Text(Words.CurrentTerm.text) }, { selection = "current"; prefs.selectedPeriod = selection; choosingTerm = false })
                        DropdownMenuItem({ Text(Words.AllItems.text) }, { selection = "all"; prefs.selectedPeriod = "all"; choosingTerm = false })
                        termOptions.forEach { term ->
                            DropdownMenuItem({ Text(term.title) }, { selection = term.key; prefs.selectedPeriod = term.key; choosingTerm = false })
                        }
                    }
                }
            }
        }
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                if (!studentId.isNullOrBlank()) {
                    refreshing = true
                    retryKey++
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            when {
                studentId.isNullOrBlank() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ExpressiveLoading()
                            Spacer(Modifier.height(8.dp))
                            Text(Words.LoadingStudentProfile.text)
                        }
                    }
                }
                mode == "final" -> FinalMarksSection(
                    years = academicYears,
                    selectedYearId = selectedYearId,
                    onYearChange = { selectedYearId = it },
                    marks = finalMarks,
                    loading = finalLoading && !refreshing,
                    error = finalError
                )
                loading && !refreshing -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ExpressiveLoading()
                }
                error != null -> {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                        Text(error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        GlassButton(onClick = { retryKey++ }) { Text(Words.Retry.text) }
                    }
                }
                subjectId != null -> {
                    val subject = subjects.firstOrNull { it.optString("subjectId") == subjectId }
                    SubjectMarksDetail(subject, client, studentId, prefs, activeTerm, weighted, ::chooseWeight) { id -> selectedMarkId = id }
                }
                mode == "points" -> {
                    val today = MeshCore.today()
                    val pending = subjects.flatMap { subject ->
                        subject.optJSONArray("marks")?.toObjectList().orEmpty().filter { mark ->
                            val deadline = mark.optString("pointDeadline")
                            !mark.optString("markText").endsWith('*') && deadline >= today && deadline != "null" &&
                                (activeTerm == null || activeTerm.contains(mark.optString("date")))
                        }.map { subject.optString("subjectName") to it }
                    }.sortedBy { it.second.optString("pointDeadline") }
                    if (pending.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(Words.NoPoints.text) }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current)) {
                            items(pending) { (subject, mark) ->
                                Text(subject, style = MaterialTheme.typography.labelLarge)
                                MarkCard(mark, showSubject = false, showDate = true) { selectedMarkId = mark.optString("id") }
                            }
                        }
                    }
                }
                mode == "subject" -> {
                    if (subjects.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(Words.NoGradedSubjects.text)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current)
                        ) {
                            items(subjects) { subject ->
                                SubjectMarksCard(subject, activeTerm, weighted) {
                                    val id = subject.optString("subjectId")
                                    val name = subject.optString("subjectName")
                                    if (id.isNotBlank()) onOpenSubject(id, name)
                                }
                            }
                        }
                    }
                }
                else -> DateMarksList(marks, weighted, loadedFrom, loadedTo, Modifier.fillMaxSize(), listState, loadingOlder, noMoreOlder, ::loadOlderMarks) { id -> selectedMarkId = id }
            }
        }
    }

    selectedMarkId?.let { id ->
        MarkDetailDialog(
            markId = id,
            personId = effectivePersonId,
            client = client,
            store = store,
            onDismiss = { selectedMarkId = null }
        )
    }
}

/**
 * Подпись сегмента ButtonGroup с фиксированной шириной.
 *
 * Ширина текста измеряется один раз в покое (до первого нажатия) и дальше не меняется:
 * без этого анимация enlarge-on-press сжимает соседние сегменты, текст переносится на
 * лишнюю строку (буквы прыгают) и высота группы дёргается.
 */
@Composable
private fun StableGroupLabel(text: String) {
    val density = LocalDensity.current
    var fixedPx by remember(text) { mutableStateOf<Int?>(null) }
    Text(
        text = text,
        modifier = Modifier
            .onSizeChanged { size ->
                if (fixedPx == null) fixedPx = size.width
            }
            .then(
                fixedPx?.let { px -> Modifier.requiredWidth(with(density) { px.toDp() }) }
                    ?: Modifier
            )
    )
}

@Composable
private fun DateMarksList(
    marks: List<JSONObject>,
    weighted: Boolean,
    from: String,
    to: String,
    modifier: Modifier = Modifier,
    listState: androidx.compose.foundation.lazy.LazyListState,
    loadingOlder: Boolean,
    noMoreOlder: Boolean,
    onLoadOlder: () -> Unit,
    onMarkClick: (String) -> Unit = {}
) {
    val grouped = remember(marks) {
        marks.groupBy { it.optString("date") }.entries.sortedByDescending { it.key }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo }.collect { info ->
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = info.totalItemsCount
            if (total > 0 && lastVisible >= total - 3 && !loadingOlder && !noMoreOlder) {
                onLoadOlder()
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current)
    ) {
        item {
            Text(
                MeshCore.dateRangeText(from, to),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
        }
        if (marks.isNotEmpty()) {
            item {
                MarksCharts(marks, weighted)
                Spacer(Modifier.height(6.dp))
            }
        }
        if (marks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(Words.NoGradesInThisPeriod.text, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            grouped.forEach { (date, dayMarks) ->
                item(key = "date-$date") {
                    Text(
                        MeshCore.dateShort(date),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }
                items(dayMarks) { mark ->
                    MarkCard(mark, showSubject = true, showDate = false, onClick = { onMarkClick(mark.optString("id")) })
                }
            }
        }
        if (loadingOlder) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingIndicator(modifier = Modifier.size(24.dp))
                }
            }
        }
        if (noMoreOlder && marks.isNotEmpty()) {
            item {
                Text(
                    Words.NoMoreGrades.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

// ------------------------------------------------------------------ графики --

@Composable
private fun MarksCharts(marks: List<JSONObject>, weighted: Boolean) {
    val summary = remember(marks) { MeshCore.summarizeMarks(marks) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GradeDistributionChart(summary)
        WeeklyTrendChart(marks, weighted)
    }
}

@Composable
private fun GradeDistributionChart(summary: JSONObject) {
    val buckets = summary.optJSONArray("byValue")?.toObjectList().orEmpty()
    val maxCount = buckets.maxOfOrNull { it.optInt("count") } ?: 0
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                Words.GradeDistribution.text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                Words.NumberOfGradesByScore.text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            if (maxCount == 0) {
                ChartEmpty(Words.NotEnoughDataForAChart.text)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().height(136.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    buckets.forEach { bucket ->
                        val grade = bucket.optInt("value")
                        val count = bucket.optInt("count")
                        val height = if (count == 0) 2.dp else (82f * count / maxCount).dp.coerceAtLeast(5.dp)
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(count.toString(), style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(4.dp))
                            Box(
                                Modifier.width(30.dp).height(height)
                                    .background(markColor(grade.toDouble()), RoundedCornerShape(6.dp))
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                grade.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class TrendPoint(val week: String, val average: Double)

@Composable
private fun WeeklyTrendChart(marks: List<JSONObject>, weighted: Boolean) {
    val points = remember(marks, weighted) { weeklyAverages(marks, weighted) }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                Words.WeeklyTrend.text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                Words.WeeklyAverageScaleFromTo.text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            if (points.isEmpty()) {
                ChartEmpty(Words.NoGradesToPlotForThisPeriod.text)
            } else {
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                val lineColor = MaterialTheme.colorScheme.primary
                val labelStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val textMeasurer = rememberTextMeasurer()
                Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                    val left = 16.dp.toPx()
                    val right = size.width - 12.dp.toPx()
                    val top = 22.dp.toPx()
                    val bottom = size.height - 10.dp.toPx()
                    (2..5).forEach { grade ->
                        val y = bottom - (grade - 2) / 3f * (bottom - top)
                        drawLine(gridColor, Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
                    }
                    fun xAt(index: Int): Float = if (points.size == 1) {
                        (left + right) / 2f
                    } else {
                        left + index * (right - left) / (points.size - 1)
                    }
                    fun yAt(value: Double): Float =
                        bottom - ((value.coerceIn(2.0, 5.0) - 2.0) / 3.0).toFloat() * (bottom - top)
                    val path = Path()
                    points.forEachIndexed { index, point ->
                        val offset = Offset(xAt(index), yAt(point.average))
                        if (index == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
                    }
                    drawPath(path, lineColor, style = Stroke(width = 3.dp.toPx()))
                    points.forEachIndexed { index, point ->
                        drawCircle(lineColor, radius = 5.dp.toPx(), center = Offset(xAt(index), yAt(point.average)))
                    }
                    // Балл — прямо внутри графика, над каждой точкой.
                    points.forEachIndexed { index, point ->
                        val text = formatMark(point.average)
                        val layout = textMeasurer.measure(text, labelStyle)
                        val x = (xAt(index) - layout.size.width / 2f)
                            .coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
                        var y = yAt(point.average) - layout.size.height - 6.dp.toPx()
                        if (y < 0f) y = yAt(point.average) + 6.dp.toPx()
                        drawText(textMeasurer, text, topLeft = Offset(x, y), style = labelStyle)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val visible = if (points.size <= 6) {
                        points
                    } else {
                        listOf(points.first(), points[points.size / 2], points.last())
                    }
                    visible.forEach { point ->
                        Text(
                            shortDate(point.week),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun weeklyAverages(marks: List<JSONObject>, weighted: Boolean): List<TrendPoint> {
    val grouped = marks.mapNotNull { mark ->
        val date = mark.optString("date")
        val value = mark.nullableDouble("value") ?: return@mapNotNull null
        if (date.isBlank()) return@mapNotNull null
        val calendar = MeshCore.parseIso(date)
        val weekday = calendar.get(Calendar.DAY_OF_WEEK)
        val daysFromMonday = (weekday + 5) % 7
        calendar.add(Calendar.DAY_OF_YEAR, -daysFromMonday)
        val week = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
        week to SimulatedGrade(value, mark.nullableDouble("weight") ?: 1.0)
    }.groupBy({ it.first }, { it.second })
    return grouped.entries.sortedBy { it.key }.takeLast(10).map { (week, values) ->
        TrendPoint(week, GradeSimulation(values, weighted).average ?: 0.0)
    }
}

private fun shortDate(iso: String): String =
    if (iso.length >= 10) iso.substring(8, 10) + "." + iso.substring(5, 7) else iso

@Composable
private fun ChartEmpty(text: String) {
    Box(Modifier.fillMaxWidth().height(68.dp), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

// ----------------------------------------------------------- итоговые оценки --

/** Ширина колонки с отметкой в таблице итоговых оценок. */
private val MARK_COLUMN_WIDTH = 40.dp

@Composable
private fun FinalMarksSection(
    years: List<JSONObject>,
    selectedYearId: String?,
    onYearChange: (String) -> Unit,
    marks: List<JSONObject>,
    loading: Boolean,
    error: String?
) {
    var menuOpen by remember { mutableStateOf(false) }
    val selectedYear = years.firstOrNull { it.optString("id") == selectedYearId }
    // В выпадающем списке: без будущих годов, сначала текущий, затем от новых к старым,
    // чтобы текущий год не прятался в конце длинного списка.
    val orderedYears = remember(years) {
        val today = MeshCore.today()
        years.asSequence()
            .filter { it.optString("beginDate").let { begin -> begin.isBlank() || begin <= today } }
            .sortedWith(
                compareByDescending<JSONObject> { it.optBoolean("currentYear") }
                    .thenByDescending { it.optString("beginDate") }
            )
            .toList()
    }

    // Колонки — только те периоды, по которым реально пришли отметки (в порядке API).
    val periodColumns = remember(marks) {
        val order = LinkedHashMap<String, String>()
        marks.forEach { subject ->
            subject.periods().forEach { period ->
                if (period.optString("markText").isBlank() && period.nullableDouble("value") == null) return@forEach
                val key = period.optString("ordinal").ifBlank { period.optString("name") }
                if (key.isNotBlank()) order.getOrPut(key) { periodColumnLabel(period) }
            }
        }
        order
    }
    val hasYear = remember(marks) { marks.any { it.optString("yearMarkText").isNotBlank() || it.nullableDouble("yearMark") != null } }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    Words.FinalResults.text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    Words.QuarterlyAndAnnualGradesBySubject.text,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                GlassOutlinedButton(onClick = { menuOpen = true }, enabled = years.isNotEmpty()) {
                    Text(
                        selectedYear?.optString("name")?.takeIf { it.isNotBlank() } ?: Words.SchoolYear.text,
                        maxLines = 1
                    )
                    Text(" ▾")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    orderedYears.forEach { year ->
                        val name = year.optString("name").ifBlank { year.optString("id") }
                        DropdownMenuItem(
                            text = { Text(if (year.optBoolean("currentYear")) Words.Current(name) else name) },
                            onClick = {
                                menuOpen = false
                                onYearChange(year.optString("id"))
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ExpressiveLoading()
            }
            error != null -> Text(
                error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            marks.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    Words.NoFinalGradesForThisYear.text,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            periodColumns.isEmpty() && !hasYear -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    Words.FinalGradesHaveYetToBePosted.text,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> FinalMarksTable(marks, periodColumns, hasYear)
        }
    }
}

/** Таблица: предметы по вертикали, периоды и годовая — по горизонтали. */
@Composable
private fun FinalMarksTable(
    marks: List<JSONObject>,
    periodColumns: Map<String, String>,
    hasYear: Boolean
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    Words.Subject.text,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                periodColumns.values.forEach { label ->
                    Text(
                        label,
                        modifier = Modifier.width(MARK_COLUMN_WIDTH),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                if (hasYear) {
                    Text(
                        Words.Year.text,
                        modifier = Modifier.width(MARK_COLUMN_WIDTH),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            HorizontalDivider()
        }
        items(marks) { subject ->
            val byKey = subject.periods().associateBy {
                it.optString("ordinal").ifBlank { it.optString("name") }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    subject.optString("subjectName").ifBlank { Words.Subject.text },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                periodColumns.keys.forEach { key ->
                    FinalMarkCell(byKey[key]?.nullableDouble("value"), byKey[key]?.optString("markText"))
                }
                if (hasYear) FinalMarkCell(subject.nullableDouble("yearMark"), subject.optString("yearMarkText"))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun FinalMarkCell(value: Double?, label: String?) {
    Text(
        if (value != null) formatMark(value) else label?.takeIf { it.isNotBlank() } ?: "—",
        modifier = Modifier.width(MARK_COLUMN_WIDTH),
        textAlign = TextAlign.Center,
        color = if (value == null) MaterialTheme.colorScheme.onSurfaceVariant else markColor(value),
        fontWeight = if (value == null) FontWeight.Normal else FontWeight.Bold,
        style = MaterialTheme.typography.titleSmall
    )
}

/** Короткая подпись периода: «I», «II»… или сокращение названия. */
private fun periodColumnLabel(period: JSONObject): String {
    val ordinal = period.optString("ordinal").trim()
    if (ordinal.isNotBlank()) return ordinal
    val name = period.optString("name").trim()
    return when {
        name.startsWith("Первая", true) -> "I"
        name.startsWith("Вторая", true) -> "II"
        name.startsWith("Третья", true) -> "III"
        name.startsWith("Четв", true) -> "IV"
        else -> name.take(3)
    }
}

private fun JSONObject.periods(): List<JSONObject> =
    optJSONArray("periods")?.toObjectList().orEmpty()

// ------------------------------------------------------------------ предметы --

private fun JSONObject.matchingPeriod(term: DiaryPeriod?): JSONObject? = term?.let { range ->
    periods().firstOrNull { it.optString("title") == range.title ||
        (it.optString("start").take(10) == range.from && it.optString("end").take(10) == range.to) }
}

private fun JSONObject.marksFor(term: DiaryPeriod?): List<JSONObject> {
    val marks = optJSONArray("marks")?.toObjectList().orEmpty()
    if (term == null) return marks
    return matchingPeriod(term)?.optJSONArray("marks")?.toObjectList() ?: marks.filter { term.contains(it.optString("date")) }
}

private fun List<JSONObject>.diaryAverage(weighted: Boolean): Double? =
    MeshCore.summarizeMarks(this).nullableDouble(if (weighted) "weightedAverage" else "average")

@Composable
private fun SubjectMarksDetail(subject: JSONObject?, client: MeshClient, studentId: String?, prefs: DiaryPreferences, term: DiaryPeriod?,
                               weighted: Boolean, chooseWeight: (Boolean) -> Unit, onMarkClick: (String) -> Unit = {}) {
    if (subject == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(Words.SubjectNotFound.text)
        }
        return
    }
    val period = subject.matchingPeriod(term)
    val subjectMarks = remember(subject, term) { subject.marksFor(term).sortedByDescending { it.optString("date") } }
    Column(modifier = Modifier.fillMaxSize()) {
        SubjectSummaryCard(subject, subjectMarks, period, weighted, term == null)
        val simulationMarks = remember(subjectMarks) {
            subjectMarks.mapNotNull { mark ->
                val value = mark.nullableDouble("value")
                val point = !mark.isNull("pointDeadline") && !mark.optString("markText").endsWith('*')
                if (value == null && !point) null else SimulatedGrade(value ?: 2.0, mark.nullableDouble("weight") ?: 1.0,
                    listOf(mark.optString("date"), mark.optString("controlForm"), mark.optString("markText"))
                        .filter(String::isNotBlank).joinToString(" · "), included = value != null)
            }
        }
        GradeSimulator(simulationMarks, client, studentId, prefs, weighted, chooseWeight)
        Spacer(Modifier.height(6.dp))
        if (subjectMarks.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(Words.NoGradesForThisSubject.text)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current)
            ) {
                item {
                    GradeCalculator(subjectMarks, weighted)
                    MarksCharts(subjectMarks, weighted)
                    Spacer(Modifier.height(6.dp))
                }
                items(subjectMarks) { mark ->
                    MarkCard(mark, showSubject = false, showDate = true, onClick = { onMarkClick(mark.optString("id")) })
                }
            }
        }
    }
}

@Composable
private fun GradeCalculator(marks: List<JSONObject>, weighted: Boolean) {
    val grades = remember(marks, weighted) {
        marks.mapNotNull { mark -> mark.nullableDouble("value")?.let { it to (if (weighted) mark.nullableDouble("weight") ?: 1.0 else 1.0) } }
    }
    if (grades.isEmpty()) return
    var target by remember { mutableIntStateOf(45) }
    GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text("${Words.GradeGoal.text} · ${formatMark(target / 10.0)}")
            Slider(value = target.toFloat(), onValueChange = { target = Math.round(it) },
                valueRange = 20f..49f, steps = 28)
            fivesNeeded(grades, target / 10.0)?.let { Text(Words.FivesRequired(it)) }
        }
    }
}

@Composable
private fun SubjectMarksCard(subject: JSONObject, term: DiaryPeriod?, weighted: Boolean, onClick: () -> Unit) {
    val name = subject.optString("subjectName").ifBlank { Words.Subject.text }
    val marks = remember(subject, term) { subject.marksFor(term) }
    val average = remember(marks, weighted) { marks.diaryAverage(weighted) }
        ?: subject.nullableDouble("average").takeIf { term == null && weighted }
    val yearMark = subject.optString("yearMarkText").takeIf { it.isNotBlank() && it != "null" }
        ?: subject.nullableDouble("yearMark")?.let(::formatMark)
    val fixed = (if (term == null) subject else subject.matchingPeriod(term))?.optString("fixedMark").orEmpty().takeIf { it.isNotBlank() && it != "null" }
    val count = marks.size
    val trend = when (subject.optString("dynamic")) {
        "UP" -> " ↑"
        "DOWN" -> " ↓"
        else -> ""
    }
    val details = buildList {
        average?.let { add(Words.Average(formatMark(it))) }
        if (count > 0) add(Words.Grades(count))
        if (term == null) yearMark?.let { add(Words.YearLabel(it)) }
        fixed?.let { add("${Words.Attested.text} · $it") }
    }.joinToString(" · ") + trend

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    name,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SubjectSummaryCard(subject: JSONObject, marks: List<JSONObject>, period: JSONObject?, weighted: Boolean, allYear: Boolean) {
    val name = subject.optString("subjectName").ifBlank { Words.Subject.text }
    val average = remember(marks, weighted) { marks.diaryAverage(weighted) }
    val fixed = (if (allYear) subject else period)?.optString("fixedMark").orEmpty().takeIf { it.isNotBlank() && it != "null" }
    val year = subject.optString("yearMarkText").takeIf { it.isNotBlank() && it != "null" }
        ?: subject.nullableDouble("yearMark")?.let(::formatMark)
    val count = marks.size
    val dynamic = subject.optString("dynamic")

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryStat(Words.AverageScore.text, formatMark(average))
                if (fixed != null) SummaryStat(Words.Attested.text, fixed)
                if (allYear && year != null) SummaryStat(Words.Year.text, year)
                SummaryStat(Words.GradeCount.text, count.toString())
            }
            if (dynamic == "UP" || dynamic == "DOWN") {
                Spacer(Modifier.height(4.dp))
                Text(
                    if (dynamic == "UP") Words.TrendRising.text else Words.TrendFalling.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (dynamic == "UP") MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun RowScope.SummaryStat(label: String, value: String) {
    Column(Modifier.weight(1f)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MarkCard(mark: JSONObject, showSubject: Boolean, showDate: Boolean, onClick: () -> Unit = {}) {
    val value = mark.nullableDouble("value")
    val markText = mark.optString("markText").takeIf { it.isNotBlank() } ?: formatMark(value)
    val weight = mark.nullableDouble("weight") ?: 1.0
    val title = if (showSubject) {
        mark.optString("subjectName").ifBlank { Words.Subject.text }
    } else {
        mark.optString("controlForm").ifBlank { Words.Grade.text }
    }
    val details = buildList {
        if (showSubject) {
            val controlForm = mark.optString("controlForm")
            if (controlForm.isNotBlank() && controlForm != "—") add(controlForm)
        }
        mark.optString("pointDeadline").takeIf { it.isNotBlank() && it != "null" && !markText.endsWith('*') }?.let {
            add(Words.Due(MeshCore.dateShort(it)))
        }
        if (showDate) {
            val date = mark.optString("date")
            if (date.isNotBlank()) add(MeshCore.dateShort(date))
        }
    }.joinToString(" · ")

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        tint = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium
                )
                if (details.isNotBlank()) {
                    Text(
                        details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val comment = mark.optString("comment")
                if (comment.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        comment,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (mark.optBoolean("hasFiles")) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_attachment),
                    contentDescription = Words.Files.text,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            WeightedGradeBadge(markText, value, weight)
        }
    }
}

private fun JSONObject.nullableDouble(key: String): Double? =
    if (isNull(key)) null else optDouble(key).takeUnless { it.isNaN() || it.isInfinite() }

private fun JSONArray.toObjectList(): List<JSONObject> =
    (0 until length()).mapNotNull { optJSONObject(it) }
