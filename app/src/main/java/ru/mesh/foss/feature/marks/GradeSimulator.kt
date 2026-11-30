package ru.mesh.foss.feature.marks

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.mesh.foss.core.*
import ru.mesh.foss.data.DiaryPreferences
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.ui.formatMark

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GradeSimulator(original: List<SimulatedGrade>, client: MeshClient, studentId: String?, prefs: DiaryPreferences,
                            weighted: Boolean, chooseWeight: (Boolean) -> Unit) {
    var open by remember(original, client, studentId) { mutableStateOf(false) }
    TextButton(onClick = { open = true }) { Text(Words.GradeSimulator.text) }
    if (!open) return
    var entries by remember { mutableStateOf(original) }
    var schoolLimits by remember { mutableStateOf<GradeThresholds?>(null) }
    var manual by remember(prefs) { mutableStateOf(prefs.thresholds) }
    val limits = manual ?: schoolLimits ?: GradeThresholds()
    val source = if (manual != null) Words.CustomThresholds else if (schoolLimits != null) Words.SchoolThresholds else Words.DefaultThresholds
    var custom by remember { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(client, studentId, attempt) {
        if (studentId.isNullOrBlank()) return@LaunchedEffect
        loadFailed = false
        try {
            val school = withContext(Dispatchers.IO) { client.getRoundingLimits(studentId) }
            val proposed = GradeThresholds(school.three ?: 2.6, school.four ?: 3.6, school.five ?: 4.6)
            if (proposed.valid && school.three != null && school.four != null && school.five != null) {
                schoolLimits = proposed
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            loadFailed = true
        }
    }
    val simulation = remember(entries, weighted) { GradeSimulation(entries, weighted) }
    val baseline = remember(original, weighted) { GradeSimulation(original, weighted).average }
    var target by remember { mutableIntStateOf(5) }
    var futureWeight by remember { mutableIntStateOf(1) }
    val weight = if (weighted) futureWeight else 1
    Dialog(onDismissRequest = { open = false }) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(Words.GradeSimulator.text, style = MaterialTheme.typography.titleLarge)
                Text("${formatMark(baseline)} → ${formatMark(simulation.average)}")
                LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = weighted, onCheckedChange = chooseWeight)
                            Text(Words.UseWeights.text)
                        }
                        TextButton(onClick = { custom = !custom }) { Text(source.text) }
                        if (loadFailed) TextButton(onClick = { attempt++ }) { Text(Words.Retry.text) }
                        if (custom) {
                            var fields by remember(limits) { mutableStateOf(listOf(limits.three, limits.four, limits.five).map { it.toString() }) }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                fields.forEachIndexed { index, field ->
                                    OutlinedTextField(field, { updated ->
                                        fields = fields.toMutableList().apply { set(index, updated) }
                                    }, Modifier.weight(1f), singleLine = true, label = { Text((index + 3).toString()) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                                }
                            }
                            val values = fields.mapNotNull { it.replace(',', '.').toDoubleOrNull() }
                            val proposed = if (values.size == 3) GradeThresholds(values[0], values[1], values[2]) else null
                            TextButton(enabled = proposed?.valid == true, onClick = {
                                proposed?.let { manual = it; prefs.thresholds = it; custom = false }
                            }) { Text(Words.Save.text) }
                            if (manual != null) TextButton(onClick = { manual = null; prefs.thresholds = null; custom = false }) {
                                Text((if (schoolLimits != null) Words.SchoolThresholds else Words.DefaultThresholds).text)
                            }
                        } else Text((3..5).joinToString("   ") { "$it ≥ ${formatMark(limits.forGrade(it))}" })
                        Text("${Words.PeriodGrade.text}  ${simulation.predicted(limits) ?: "—"}")
                        IntMenu(Words.GradeGoal.text, target, 3..5) { target = it }
                        if (weighted) IntMenu(Words.Weight.text, futureWeight, 1..10) { futureWeight = it }
                        val threshold = limits.forGrade(target)
                        (5 downTo 4).forEach { next ->
                            Text(Words.GradesToReach(next, simulation.needed(threshold, next, weight)?.toString() ?: "—"))
                        }
                        (2..3).forEach { next ->
                            Text(Words.GradesInReserve(next, simulation.margin(threshold, next, weight)?.toString() ?: "—"))
                        }
                    }
                    items(entries.size) { index ->
                        val grade = entries[index]
                        fun edit(updated: SimulatedGrade) {
                            entries = entries.toMutableList().apply { set(index, updated) }
                        }
                        Column {
                            Text(grade.label.ifBlank { Words.SimulatedGrade.text }, style = MaterialTheme.typography.bodySmall)
                            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.Center) {
                                Checkbox(grade.included, onCheckedChange = { edit(grade.copy(included = it)) })
                                NumberMenu(formatMark(grade.value), (1..5).toList()) { edit(grade.copy(value = it.toDouble())) }
                                if (weighted) NumberMenu("×${formatMark(grade.weight)}", (1..10).toList()) {
                                    edit(grade.copy(weight = it.toDouble()))
                                }
                                if (index >= original.size) TextButton(onClick = {
                                    entries = entries.toMutableList().apply { removeAt(index) }
                                }) { Text("−") }
                            }
                        }
                    }
                    item {
                        TextButton(onClick = { entries = entries + SimulatedGrade(5.0, 1.0) }) {
                            Text(Words.AddSimulatedGrade.text)
                        }
                    }
                }
                TextButton(onClick = { open = false }, modifier = Modifier.align(Alignment.End)) { Text(Words.Close.text) }
            }
        }
    }
}

@Composable
private fun IntMenu(label: String, current: Int, choices: IntRange, select: (Int) -> Unit) =
    NumberMenu("$label · $current", choices.toList(), select)

@Composable
private fun NumberMenu(title: String, choices: List<Int>, select: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) { Text(title) }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            choices.forEach { number ->
                DropdownMenuItem(text = { Text(number.toString()) }, onClick = { expanded = false; select(number) })
            }
        }
    }
}
