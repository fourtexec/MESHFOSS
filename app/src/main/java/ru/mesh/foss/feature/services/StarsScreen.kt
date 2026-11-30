package ru.mesh.foss.feature.services

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.*
import java.util.Calendar

@Composable
internal fun StarsScreen(client: MeshClient, personId: String, classUid: String?, school: Long?, grade: Int?) {
    var tab by rememberSaveable { mutableStateOf(Words.GiftStore) }
    var refresh by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var gift by remember { mutableStateOf<SchoolGift?>(null) }
    var recipient by remember { mutableStateOf<StarPerson?>(null) }
    var visiting by remember { mutableStateOf<StarPerson?>(null) }
    val scope = rememberCoroutineScope()
    fun act(action: () -> Unit) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) { action() }
                gift = null
                recipient = null
                message = Words.StarSuccess.text
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = MeshCore.describeError(e)
            } finally {
                busy = false
                refresh++
            }
        }
    }
    message?.let { Text(it) }
    key(refresh) {
        SchoolLoad({ client.getStarProfile(personId) }) { profile ->
            val id = profile.id?.takeIf { it > 0 }
            if (id == null) {
                Text(Words.NoData.text)
                return@SchoolLoad
            }
            val targetGift = gift
            val targetPerson = recipient
            if (targetGift != null) {
                TextButton({ gift = null; recipient = null }, enabled = !busy) { Text(Words.Cancel.text) }
                Text(listOfNotNull(targetGift.title, targetGift.cost?.let { "★ $it" }).joinToString(" · "))
                if (targetPerson == null) {
                    StarDirectory(client, classUid, school, selecting = true, show = { recipient = it },
                        eligible = { targetGift.canSend(profile, it) })
                } else {
                    GiftConfirmation(targetPerson, busy || client.previewMode, cancel = { recipient = null }) { note, anonymous ->
                        act { client.sendStarGift(profile, targetGift, targetPerson, note, anonymous) }
                    }
                }
                return@SchoolLoad
            }
            val guest = visiting
            if (guest != null) {
                TextButton({ visiting = null }) { Text(Words.Close.text) }
                Text(guest.name)
                if (guest.showsGifts == true && guest.id != null) {
                    StarHistoryView(client, guest.id, publicOnly = true)
                }
                return@SchoolLoad
            }
            SelectionContainer {
                Text(listOfNotNull(profile.balance?.let { "★ $it" }, profile.level?.let { "${Words.StarLevel.text} $it" },
                    profile.xp?.let { xp -> profile.nextXp?.let { "$xp / $it XP" } ?: "$xp XP" },
                    profile.code?.let { "${Words.StarCode.text} $it" }).joinToString(" · "))
            }
            SchoolChoices(listOf(Words.GiftStore, Words.StarReceived, Words.StarTasks, Words.StarClassmates, Words.StarRating),
                tab, { it.text }) { tab = it }
            when (tab) {
                Words.GiftStore -> {
                    var tier by rememberSaveable { mutableIntStateOf(0) }
                    val tiers = listOf(Words.AllItems.text, "≤ 50 ★", "51–200 ★", "> 200 ★")
                    SchoolChoices(tiers.indices.toList(), tier, { tiers[it] }) { tier = it }
                    if (profile.dailyGift == true) {
                        TextButton({ act { client.claimDailyGift(profile) } }, enabled = !busy && !client.previewMode) { Text(Words.StarDaily.text) }
                    }
                    key(tier) {
                        SchoolPage(50, { client.getGifts(it) }, visible = { matchesGiftTier(it.cost, tier) }) { reward ->
                            SchoolCard(reward.title, listOf(reward.cost?.let { "★ $it" }, reward.description)) {
                                val cost = reward.cost
                                TextButton({ gift = reward }, enabled = !busy && !reward.id.isNullOrBlank() && cost != null &&
                                    cost >= 0 && (profile.balance ?: -1) >= cost && (reward.stock ?: 1) > 0) { Text(Words.StarSend.text) }
                            }
                        }
                    }
                }
                Words.StarReceived -> StarHistoryView(client, id)
                Words.StarTasks -> StarWorksView(client, profile, id, grade, !busy && !client.previewMode) { work ->
                    act { client.claimStarWork(profile, work) }
                }
                Words.StarClassmates -> StarDirectory(client, classUid, school, selecting = false, show = { visiting = it })
                Words.StarRating -> {
                    if (classUid.isNullOrBlank()) Text(Words.NoData.text)
                    else {
                        val month = MeshCore.today().take(7)
                        val lastDay = Calendar.getInstance().apply {
                            set(month.take(4).toInt(), month.takeLast(2).toInt() - 1, 1)
                        }.getActualMaximum(Calendar.DAY_OF_MONTH)
                        SchoolPage(50, { page -> client.getStarRanking(classUid, "$month-01", "$month-$lastDay", page) }) {
                            val name = listOfNotNull(it.first, it.last).joinToString(" ").trim().ifEmpty { Words.StarStudent.text }
                            SchoolCard(listOfNotNull(it.rank?.let { rank -> "#$rank" }, name).joinToString(" · "), listOf(it.spent?.let { n -> "★ $n" }))
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun GiftConfirmation(person: StarPerson, disabled: Boolean, cancel: () -> Unit, send: (String, Boolean) -> Unit) {
    var comment by remember { mutableStateOf("") }
    var anonymous by remember { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(cancel, enabled = !disabled) { Text("${Words.StarRecipient.text} · ${person.name}") }
        OutlinedTextField(comment, { comment = it }, label = { Text(Words.Comment.text) })
        Row { Checkbox(anonymous, { anonymous = it }); Text(Words.StarAnonymous.text) }
        Button({ send(comment, anonymous) }, enabled = !disabled) { Text(Words.StarSend.text) }
    }
}

@Composable
private fun StarHistoryView(client: MeshClient, id: Long, publicOnly: Boolean = false) {
    var kind by rememberSaveable { mutableStateOf(Words.StarReceived) }
    SchoolChoices(listOf(Words.StarReceived, Words.StarSent), kind, { it.text }) { kind = it }
    val sent = kind == Words.StarSent
    key(id, sent) {
        SchoolPage(50, { client.getStarHistory(id, sent, it) }, visible = { !publicOnly || it.mode == "PUBLIC" }) {
            SchoolCard(it.name, listOf(it.visiblePerson(sent), it.comment, it.date?.let { d -> DateText.formatDateTime(d, UiLanguage.locale) }))
        }
    }
}

@Composable
private fun StarWorksView(client: MeshClient, profile: StarProfile, id: Long, grade: Int?, canClaim: Boolean, claim: (StarWork) -> Unit) {
    var section by rememberSaveable { mutableStateOf(Words.Available) }
    var detail by remember { mutableStateOf<String?>(null) }
    val selected = detail
    if (selected != null) {
        TextButton({ detail = null }) { Text(Words.Close.text) }
        key(selected) {
            SchoolLoad({ client.getStarWork(id, selected) }) { work ->
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SchoolCard(work.title, listOf(work.description, work.points?.let { "★ $it" }) + work.materials.orEmpty().map { it.title }) {
                        if (work.claimable && selected == work.id) TextButton({ claim(work) }, enabled = canClaim) { Text(Words.StarClaim.text) }
                    }
                }
            }
        }
        return
    }
    SchoolChoices(listOf(Words.Available, Words.StarWon), section, { it.text }) { section = it }
    key(section) {
        SchoolPage(20, { client.getStarWorks(id, grade, section == Words.StarWon, it) }) { work ->
            SchoolCard(work.title, listOf(work.points?.let { "★ $it" }, work.description)) {
                TextButton({ detail = work.id }, enabled = !work.id.isNullOrBlank()) { Text(Words.Open.text) }
                if (work.claimable) TextButton({ claim(work) }, enabled = canClaim && profile.id == id) { Text(Words.StarClaim.text) }
            }
        }
    }
}
