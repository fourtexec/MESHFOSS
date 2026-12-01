package ru.mesh.foss.feature.services

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.mesh.foss.core.UiLanguage
import ru.mesh.foss.core.Words
import ru.mesh.foss.data.LocalClubStore
import ru.mesh.foss.data.model.LocalClub
import ru.mesh.foss.ui.GlassButton
import ru.mesh.foss.ui.GlassFilterChip
import ru.mesh.foss.ui.LocalLiquidBottomPadding
import java.text.DateFormatSymbols
import java.util.UUID

@Composable
internal fun LocalClubsPanel(store: LocalClubStore, student: String, preview: Boolean) {
    var clubs by remember(store, student, preview) { mutableStateOf(store.read(student, preview)) }
    var editing by rememberSaveable(student, preview) { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable(student, preview) { mutableStateOf<String?>(null) }
    val names = DateFormatSymbols(UiLanguage.locale).shortWeekdays
    val weekdays = (1..7).associateWith { names[it % 7 + 1] }
    fun save(club: LocalClub) { clubs = store.save(student, preview, club) }

    LazyColumn(contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            GlassButton(onClick = { editing = UUID.randomUUID().toString() }, modifier = Modifier.fillMaxWidth()) {
                Text(Words.ClubAdd.text)
            }
        }
        if (clubs.isEmpty()) item { Text(Words.ClubHint.text) }
        items(clubs, key = { it.id }) { club ->
            val days = club.days.sorted().joinToString(", ") { weekdays.getValue(it) }
            SchoolCard(club.title, listOf("$days · ${club.start}–${club.end}", club.room, club.teacher)) {
                Row(Modifier.fillMaxWidth().toggleable(club.enabled, role = Role.Switch,
                    onValueChange = { save(club.copy(enabled = it)) }).heightIn(min = 48.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(Words.ClubShow.text, Modifier.weight(1f))
                    Switch(checked = club.enabled, onCheckedChange = null)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton({ editing = club.id }) { Text(Words.ClubEdit.text) }
                    TextButton({ deleting = club.id }) { Text(Words.ClubDelete.text) }
                }
            }
        }
    }
    editing?.let { id ->
        key(id) {
            ClubEditor(clubs.find { it.id == id } ?: LocalClub(id), weekdays, { editing = null }) {
                save(it)
                editing = null
            }
        }
    }
    deleting?.let { id ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text(Words.ClubDeletePrompt.text) },
            text = { Text(clubs.find { it.id == id }?.title.orEmpty()) },
            confirmButton = { TextButton({ clubs = store.delete(student, preview, id); deleting = null }) { Text(Words.ClubDelete.text) } },
            dismissButton = { TextButton({ deleting = null }) { Text(Words.Cancel.text) } })
    }
}

@Composable
private fun ClubEditor(club: LocalClub, weekdays: Map<Int, String>, dismiss: () -> Unit, save: (LocalClub) -> Unit) {
    var title by rememberSaveable { mutableStateOf(club.title) }
    var room by rememberSaveable { mutableStateOf(club.room) }
    var teacher by rememberSaveable { mutableStateOf(club.teacher) }
    var start by rememberSaveable { mutableStateOf(club.start) }
    var end by rememberSaveable { mutableStateOf(club.end) }
    var days by rememberSaveable { mutableIntStateOf(club.days.sumOf { 1 shl it }) }
    val draft = club.copy(title = title.trim(), room = room.trim(), teacher = teacher.trim(), start = start.trim(),
        end = end.trim(), days = weekdays.keys.filterTo(mutableSetOf()) { days and (1 shl it) != 0 })
    AlertDialog(onDismissRequest = dismiss, title = { Text(Words.LocalClubLabel.text) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, singleLine = true, label = { Text(Words.ClubTitle.text) })
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    weekdays.forEach { (day, label) ->
                        GlassFilterChip(day in draft.days, { days = days xor (1 shl day) }, { Text(label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(start, { start = it }, Modifier.weight(1f), singleLine = true,
                        label = { Text(Words.ClubStart.text) }, placeholder = { Text("16:50") })
                    OutlinedTextField(end, { end = it }, Modifier.weight(1f), singleLine = true,
                        label = { Text(Words.ClubEnd.text) }, placeholder = { Text("18:20") })
                }
                if (!draft.validTimes) Text(Words.ClubTimeHint.text,
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                OutlinedTextField(room, { room = it }, singleLine = true, label = { Text(Words.ClubRoom.text) })
                OutlinedTextField(teacher, { teacher = it }, singleLine = true, label = { Text(Words.Teacher.text) })
            }
        },
        confirmButton = { TextButton({ save(draft) }, enabled = draft.valid) { Text(Words.Save.text) } },
        dismissButton = { TextButton(dismiss) { Text(Words.Cancel.text) } })
}
