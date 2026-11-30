@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.mesh.foss.feature.schedule

import ru.mesh.foss.core.*
import ru.mesh.foss.data.*
import ru.mesh.foss.ui.*
import ru.mesh.foss.feature.marks.MarkDetailDialog
import ru.mesh.foss.R

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private fun JSONObject.nullableDouble(key: String): Double? =
    if (isNull(key)) null else optDouble(key).takeUnless { it.isNaN() || it.isInfinite() }

@Composable
fun ScheduleScreen(
    store: SessionStore,
    client: MeshClient,
    studentId: String?,
    personId: String? = null,
    onHomeworkClick: (HomeworkTarget) -> Unit = {},
    onFoodClick: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(studentId != null) }
    // Обновление свайпом «потянуть»: список остаётся, крутится индикатор.
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var lessons by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var selectedDate by remember { mutableStateOf(MeshCore.today()) }
    var selectedMarkId by remember { mutableStateOf<String?>(null) }
    val effectivePersonId = personId?.takeIf { it.isNotBlank() } ?: store.personId

    fun load() {
        if (studentId.isNullOrBlank()) {
            loading = false
            refreshing = false
            return
        }
        loading = true
        error = null
        scope.launch {
            try {
                val arr = withContext(Dispatchers.IO) { client.getSchedule(studentId, selectedDate) }
                lessons = (0 until arr.length()).map { arr.getJSONObject(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = MeshCore.describeError(e)
            } finally {
                loading = false
                refreshing = false
            }
        }
    }

    LaunchedEffect(studentId, selectedDate) { load() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .swipeDays(
                onPrev = { selectedDate = MeshCore.addDays(selectedDate, -1) },
                onNext = { selectedDate = MeshCore.addDays(selectedDate, 1) }
            )
    ) {
        DaySelector(
            date = selectedDate,
            onPrev = { selectedDate = MeshCore.addDays(selectedDate, -1) },
            onNext = { selectedDate = MeshCore.addDays(selectedDate, 1) },
            onDateSelected = { selectedDate = it }
        )
        Spacer(Modifier.height(4.dp))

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
            loading && !refreshing -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ExpressiveLoading()
            }
            error != null -> {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    GlassButton(onClick = { load() }) { Text(Words.Retry.text) }
                }
            }
            lessons.none { it.optString("subject").let { s -> s.isNotBlank() && s != "—" } } ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(Words.NoLessons.text)
                }
            else -> PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = { refreshing = true; load() },
                modifier = Modifier.weight(1f)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current)
                ) {
                items(lessons.filter { it.optString("subject").let { s -> s.isNotBlank() && s != "—" } }) { lesson ->
                    val begin = lesson.optString("begin").takeIf { it.isNotBlank() && it != "null" }
                    val end = lesson.optString("end").takeIf { it.isNotBlank() && it != "null" }
                    val teacher = lesson.optString("teacher")
                    val room = lesson.optString("room")
                    val homework = lesson.optString("homework")

                    GlassCard(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        tint = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // M3E: время урока — выразительная тональная пилюля.
                            // В Liquid остаётся прозрачная колонка: M3E-пилюля на стекле не нужна.
                            val liquid = LocalDesign.current == Design.LIQUID
                            val timeColor = if (liquid) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                            Surface(
                                modifier = Modifier.width(74.dp),
                                shape = MaterialTheme.shapes.large,
                                color = if (liquid) {
                                    Color.Transparent
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        begin ?: "—",
                                        fontWeight = FontWeight.Bold,
                                        color = timeColor
                                    )
                                    if (end != null) {
                                        Text(
                                            end,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = timeColor.copy(alpha = 0.75f)
                                        )
                                    }
                                }
                            }
                            // Чуть больше воздуха между временем урока и содержанием.
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    lesson.optString("subject").ifBlank { Words.LessonLabel.text },
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val details = listOfNotNull(
                                    room.takeIf { it.isNotBlank() },
                                    teacher.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (details.isNotBlank()) {
                                    Text(
                                        details,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (homework.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        Words.Homework(homework),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable {
                                            onHomeworkClick(
                                                HomeworkTarget(
                                                    date = lesson.optString("date").ifBlank { selectedDate },
                                                    subjectId = lesson.optString("subjectId"),
                                                    subjectName = lesson.optString("subject"),
                                                    text = homework
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                            val marks = lesson.optJSONArray("marks")
                            val attendance = lesson.optString("attendance")
                            val attendanceTone = lesson.optString("attendanceTone")
                            if (attendance.isNotBlank() || (marks != null && marks.length() > 0)) {
                                Spacer(Modifier.width(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (attendance.isNotBlank()) {
                                        AttendanceBadge(attendance, attendanceTone)
                                    }
                                    if (marks != null) {
                                        for (i in 0 until marks.length()) {
                                            val m = marks.optJSONObject(i) ?: continue
                                            val v = m.nullableDouble("value")
                                            val mt = m.optString("markText").takeIf { it.isNotBlank() } ?: formatMark(v)
                                            val w = m.nullableDouble("weight") ?: 1.0
                                            Box(
                                                modifier = Modifier.clickable {
                                                    val id = m.optString("id")
                                                    if (id.isNotBlank()) selectedMarkId = id
                                                }
                                            ) {
                                                WeightedGradeBadge(mt, v, w)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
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

@Composable
private fun AttendanceBadge(text: String, tone: String) {
    val liquid = LocalDesign.current == Design.LIQUID
    val color = when (tone) {
        "red" -> MaterialTheme.colorScheme.error
        "cyan" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (liquid) Color.Transparent else color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            color = color,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall
        )
    }
}
