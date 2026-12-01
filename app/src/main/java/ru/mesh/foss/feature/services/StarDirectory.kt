package ru.mesh.foss.feature.services

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.mesh.foss.core.Words
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.StarPerson

@Composable
internal fun StarDirectory(client: MeshClient, classUid: String?, school: Long?, selecting: Boolean,
                           show: (StarPerson) -> Unit, eligible: (StarPerson) -> Boolean = { it.showsGifts == true }) {
    var tab by rememberSaveable { mutableStateOf(Words.StarMyClass) }
    var name by rememberSaveable { mutableStateOf("") }
    val options = listOfNotNull(Words.StarMyClass, Words.StarOtherClass.takeIf { school != null }, Words.StarCode)
    SchoolChoices(options, tab, { it.text }) { tab = it; name = "" }
    if (tab != Words.StarCode) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(Words.StarFind.text) })
    }
    val row: @Composable (StarPerson) -> Unit = { person ->
        SchoolCard(person.name.ifBlank { Words.StarStudent.text }, listOf(Words.StarBirthday.text.takeIf { person.birthday == true })) {
            if (person.id != null && eligible(person)) {
                TextButton({ show(person) }) { Text(if (selecting) Words.StarRecipient.text else Words.StarReceived.text) }
            } else if (selecting && person.accepts != true) {
                Text(Words.StarRecipientClosed.text, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    val matches: (StarPerson) -> Boolean = { it.name.contains(name.trim(), ignoreCase = true) }
    when (tab) {
        Words.StarCode -> {
            var code by remember { mutableStateOf("") }
            var search by remember { mutableStateOf("") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(code, { code = it }, Modifier.weight(1f), singleLine = true, label = { Text(Words.StarCode.text) })
                TextButton({ search = code.trim() }, enabled = code.isNotBlank()) { Text(Words.OlympiadSearch.text) }
            }
            if (search.isNotBlank()) key(search) { SchoolLoad({ client.getStarPerson(search) }) { row(it) } }
        }
        Words.StarOtherClass -> if (school != null) {
            SchoolLoad({ client.getStarClasses(school) }) { classes ->
                var selected by remember { mutableStateOf(classes.firstOrNull { it.uid == classUid } ?: classes.firstOrNull()) }
                SchoolChoices(classes, selected, { it.label }) { selected = it }
                val uid = selected?.uid
                if (uid.isNullOrBlank()) Text(Words.NoData.text)
                else key(uid) { SchoolPage(Int.MAX_VALUE, { client.getClassmates(uid) }, visible = matches, row = row) }
            }
        }
        else -> if (classUid.isNullOrBlank()) Text(Words.NoData.text)
            else key(classUid) { SchoolPage(Int.MAX_VALUE, { client.getClassmates(classUid) }, visible = matches, row = row) }
    }
}
