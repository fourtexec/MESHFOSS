package ru.mesh.foss.feature.dashboard

import ru.mesh.foss.feature.settings.LocalDiaryRefresh
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.mesh.foss.app.NavTabs
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.feature.services.serviceTitles
import ru.mesh.foss.ui.*

private data class DiaryRow(val title: String, val subtitle: String, val open: () -> Unit)

@Composable
internal fun DashboardScreen(client: MeshClient, student: String?, open: (String) -> Unit,
                            openSchedule: (String) -> Unit, openHomework: (HomeworkTarget) -> Unit, openSubject: (String, String) -> Unit,
                            openService: (String) -> Unit, search: Boolean) {
    var today by rememberSaveable { mutableStateOf(MeshCore.today()) }
    var query by rememberSaveable { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            if (search) OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
                label = { Text(Words.OlympiadSearch.text) }, singleLine = true)
            else Row {
                GlassFilterChip(today == MeshCore.today(), { today = MeshCore.today() }, { Text(Words.Today.text) })
                val tomorrow = MeshCore.addDays(MeshCore.today(), 1)
                GlassFilterChip(today == tomorrow, { today = tomorrow }, { Text(Words.Tomorrow.text) })
                TextButton(onClick = { reload++ }) { Text(Words.Refresh.text) }
            }
        }
        if (search) {
            val tabs = NavTabs.ALL.filter { it != "search" && NavTabs.label(it).contains(query.trim(), true) }
            items(tabs) { tab -> TextButton(onClick = { open(tab) }) { Text(NavTabs.label(tab)) } }
            val services = serviceTitles().filter { it.second.contains(query.trim(), true) }
            items(services) { (id, name) -> TextButton(onClick = { openService(id) }) { Text(name) } }
        }
        if (student != null && (!search || query.isNotBlank())) {
            items(listOf("schedule", "homeworks", "marks"), key = { "section-$it" }) { section ->
                var rows by remember(student, today, reload) { mutableStateOf<List<DiaryRow>?>(null) }
                var error by remember(student, today, reload) { mutableStateOf<String?>(null) }
                LaunchedEffect(client, student, today, reload, LocalDiaryRefresh.current) {
                    error = null
                    try {
                        rows = withContext(Dispatchers.IO) {
                            when (section) {
                                "schedule" -> {
                                    val lessons = client.getSchedule(student, today)
                                    (0 until lessons.length()).mapNotNull { lessons.optJSONObject(it) }.map {
                                        DiaryRow(it.optString("subject"),
                                            listOf(it.optString("begin"), it.optString("room"), it.optString("teacher"))
                                                .filter(String::isNotBlank).joinToString(" · ")) { openSchedule(today) }
                                    }
                                }
                                "homeworks" -> client.getHomeworks(student, today, MeshCore.addDays(today, 7))
                                    .filter { search || !it.optBoolean("isDone") }.sortedBy { it.optString("dueDate") }.map {
                                        val target = HomeworkTarget(it.optString("dueDate"), it.optString("subjectId"),
                                            it.optString("subjectName"), it.optString("description"))
                                        DiaryRow(target.subjectName, listOf(target.date, target.text).joinToString(" · ")) { openHomework(target) }
                                    }
                                else -> client.getMarks(student, MeshCore.addDays(today, -7), today)
                                    .sortedByDescending { it.optString("date") }.map {
                                        val subject = it.optString("subjectName")
                                        DiaryRow(listOf(it.optString("markText"), subject).joinToString(" · "),
                                            listOf(it.optString("date"), it.optString("controlForm")).joinToString(" · ")) {
                                            openSubject(it.optString("subjectId"), subject)
                                        }
                                    }
                            }
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { error = MeshCore.describeError(e) }
                }
                val visible = rows.orEmpty().filter { !search || (it.title + " " + it.subtitle).contains(query.trim(), true) }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(NavTabs.label(section), style = MaterialTheme.typography.titleMedium)
                    if (error != null) TextButton(onClick = { reload++ }) { Text("${error.orEmpty()} · ${Words.Retry.text}") }
                    else if (rows == null) LinearProgressIndicator()
                    else if (visible.isEmpty()) Text(Words.NoData.text)
                    for (row in if (search) visible else visible.take(8)) {
                        GlassCard(Modifier.fillMaxWidth().clickable(onClick = row.open)) {
                            Column(Modifier.padding(12.dp)) {
                                Text(row.title, style = MaterialTheme.typography.titleSmall)
                                Text(row.subtitle, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
