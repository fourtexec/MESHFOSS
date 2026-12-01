package ru.mesh.foss.feature.services

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.mesh.foss.core.Words
import ru.mesh.foss.data.SessionStore
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.*

@Composable
internal fun ClubsScreen(client: MeshClient, store: SessionStore, student: String) {
    val tabs = listOf(Words.AllItems, Words.ClubEnrolled, Words.LocalClubs, Words.ClubOpen, Words.ClubFree)
    var tab by rememberSaveable { mutableStateOf(Words.AllItems) }
    var input by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    SchoolChoices(tabs, tab, { it.text }) { tab = it }
    if (tab == Words.LocalClubs) {
        LocalClubsPanel(store.localClubs, student, client.previewMode)
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(input, { input = it }, Modifier.weight(1f), singleLine = true, label = { Text(Words.Clubs.text) })
        TextButton({ query = input.trim() }) { Text(Words.OlympiadSearch.text) }
    }
    key(tab, query) {
        if (tab == Words.ClubEnrolled) {
            SchoolPage(Int.MAX_VALUE, { client.getEnrolledClubs(student) }, visible = {
                listOf(it.name, it.school, it.teacher, it.address, it.schedule).any { text -> text.orEmpty().contains(query, true) }
            }) { group ->
                SchoolCard(group.name ?: group.id?.let { "#$it" }, listOf(group.school, group.address, group.teacher, group.schedule))
            }
        } else {
            SchoolPage(25, { page -> client.findClubs(query, true.takeIf { tab == Words.ClubOpen }, page) }, visible = {
                when (tab) {
                    Words.ClubFree -> it.isFreeClub
                    Words.ClubOpen -> it.open == true
                    else -> true
                }
            }) { club ->
                var detail by remember(club) { mutableStateOf(false) }
                SchoolCard(club.title ?: club.program ?: club.category, listOf(club.organization?.name, club.financing, club.schedule)) {
                    TextButton({ detail = !detail }) { Text(if (detail) Words.Close.text else Words.Open.text) }
                    if (detail) SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            clubDetails(club).filterNotNull().filter(String::isNotBlank).distinct().forEach { Text(it) }
                        }
                    }
                }
            }
        }
    }
}

private fun clubDetails(c: SchoolClub): List<String?> = buildList {
    add(c.id?.let { "#$it" })
    addAll(listOf(c.category, c.program, c.description, c.type, c.level, c.placeService?.name, c.placeService?.address?.fullAddress))
    add(c.availablePlaces?.let { "${Words.ClubPlaces.text} · $it" })
    if (c.open == true) add(Words.ClubOpen.text)
    add(c.payment?.sumPerLesson?.let { "${Words.ClubPerLesson.text} · $it ₽" })
    add(c.payment?.sumPerPeriod?.let { "${Words.ClubPerPeriod.text} · $it ₽" })
    listOf(Words.ClubAgeBoys to c.ageMale, Words.ClubAgeGirls to c.ageFemale).forEach { (label, age) ->
        if (age?.minValue != null || age?.maxValue != null) add("${label.text} · ${age?.minValue ?: "…"}–${age?.maxValue ?: "…"}")
    }
    c.duration?.let { add("${Words.ClubDuration.text} · ${listOf(it.years, it.months, it.weeks, it.days).joinToString(" / ") { n -> n?.toString() ?: "—" }}") }
    c.slots.orEmpty().mapNotNull { it.serviceClass }.forEach { slot ->
        add(slot.serviceClassName)
        add(slot.teacher)
        addAll(slot.learnSchedule.orEmpty().map { it.scheduleString })
    }
    c.contacts.orEmpty().forEach { contact -> add(listOfNotNull(contact.position, contact.name, contact.phone, contact.email).joinToString(" · ")) }
}
