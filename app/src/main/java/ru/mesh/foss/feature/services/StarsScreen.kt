package ru.mesh.foss.feature.services

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import ru.mesh.foss.ui.LocalLiquidBottomPadding
import ru.mesh.foss.ui.GlassButton
import ru.mesh.foss.ui.GlassCard
import ru.mesh.foss.ui.GlassTonalButton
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
    val dock = LocalLiquidBottomPadding.current
    // Keep checkout controls and the catalogue's scroll viewport above the floating navigation.
    Column(Modifier.fillMaxSize().padding(bottom = dock), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CompositionLocalProvider(LocalLiquidBottomPadding provides 0.dp) {
            StarPages(client, personId, classUid, school, grade)
        }
    }
}

@Composable
private fun StarPages(client: MeshClient, personId: String, classUid: String?, school: Long?, grade: Int?) {
    var tab by rememberSaveable { mutableStateOf(Words.GiftStore) }
    var showSent by rememberSaveable { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var gift by remember { mutableStateOf<SchoolGift?>(null) }
    var recipient by remember { mutableStateOf<StarPerson?>(null) }
    var visiting by remember { mutableStateOf<StarPerson?>(null) }
    val scope = rememberCoroutineScope()
    fun back() {
        when {
            busy -> Unit
            recipient != null -> recipient = null
            gift != null -> gift = null
            else -> visiting = null
        }
    }
    BackHandler(enabled = gift != null || visiting != null || busy) { back() }
    fun act(purchase: Boolean = false, toSelf: Boolean = false, action: () -> Unit) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) { action() }
                gift = null
                recipient = null
                if (purchase) {
                    showSent = !toSelf
                    tab = Words.StarReceived
                }
                message = Words.StarSuccess.text
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = MeshCore.describeError(e)
                if (purchase) {
                    gift = null
                    recipient = null
                    showSent = !toSelf
                    tab = Words.StarReceived
                    message = "${message.orEmpty()} ${Words.StarCheckHistory.text}"
                }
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
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(targetGift.title.orEmpty(), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton({ back() }, enabled = !busy) { Text(Words.Cancel.text) }
                }
                if (targetPerson == null) {
                    val self = StarPerson(id, Words.StarSelf.text, null, true, true, false)
                    GlassTonalButton({ recipient = self }, enabled = targetGift.canSend(profile, self)) { Text(Words.StarSelf.text) }
                    StarDirectory(client, classUid, school, selecting = true, show = { recipient = it },
                        eligible = { targetGift.canSend(profile, it) })
                } else {
                    GiftConfirmation(client, profile, targetGift, targetPerson, busy) { note, anonymous ->
                        act(purchase = true, toSelf = targetPerson.id == profile.id) { client.sendStarGift(profile, targetGift, targetPerson, note, anonymous) }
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
            GlassCard(tint = MaterialTheme.colorScheme.secondaryContainer) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(Words.StarBalance.text, style = MaterialTheme.typography.labelMedium)
                        Text(profile.balance?.let { "★ $it" } ?: "—", style = MaterialTheme.typography.headlineSmall)
                    }
                    Column(Modifier.weight(2f), horizontalAlignment = Alignment.End) {
                        val level = profile.level?.let { "${Words.StarLevel.text} $it" }
                        val xp = profile.xp?.let { xp -> profile.nextXp?.let { "$xp / $it XP" } ?: "$xp XP" }
                        Text(listOfNotNull(level, xp).joinToString(" · "), style = MaterialTheme.typography.labelMedium)
                        profile.code?.let { SelectionContainer { Text("${Words.StarCode.text} $it", style = MaterialTheme.typography.bodySmall) } }
                    }
                }
            }
            SchoolChoices(listOf(Words.GiftStore, Words.StarReceived, Words.StarTasks, Words.StarClassmates, Words.StarRating),
                tab, { it.text }) { showSent = false; tab = it; message = null }
            when (tab) {
                Words.GiftStore -> {
                    var tier by rememberSaveable { mutableIntStateOf(0) }
                    val tiers = listOf(Words.AllItems.text, "≤ 50 ★", "51–200 ★", "> 200 ★")
                    SchoolChoices(tiers.indices.toList(), tier, { tiers[it] }) { tier = it }
                    if (profile.dailyGift == true) {
                        TextButton({ act { client.claimDailyGift(profile) } }, enabled = !busy) { Text(Words.StarDaily.text) }
                    }
                    GiftCatalogue(client, profile, tier, enabled = !busy) { gift = it }
                }
                Words.StarReceived -> StarHistoryView(client, id, initiallySent = showSent)
                Words.StarTasks -> StarWorksView(client, profile, id, grade, !busy) { work ->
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
private fun GiftConfirmation(client: MeshClient, profile: StarProfile, gift: SchoolGift, person: StarPerson,
                             busy: Boolean, send: (String, Boolean) -> Unit) {
    var comment by rememberSaveable { mutableStateOf("") }
    var anonymous by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(Words.StarRecipient.text, style = MaterialTheme.typography.labelMedium)
                Text(person.name.ifBlank { Words.StarStudent.text }, style = MaterialTheme.typography.titleMedium)
                Text("${Words.StarCost.text}   ★ ${gift.cost}")
                Text("${Words.StarBalance.text}   ${profile.balance} → ${(profile.balance ?: 0) - (gift.cost ?: 0)} ★")
            }
        }
        OutlinedTextField(comment, { comment = it }, Modifier.fillMaxWidth(), enabled = !busy, maxLines = 4,
            label = { Text(Words.Comment.text) })
        Row(Modifier.fillMaxWidth().toggleable(value = anonymous, enabled = !busy, role = Role.Checkbox,
            onValueChange = { anonymous = it }).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Checkbox(anonymous, onCheckedChange = null)
            Text(Words.StarAnonymous.text)
        }
        GlassButton({ send(comment.trim(), anonymous) }, Modifier.fillMaxWidth(), enabled = !busy) {
            Text(if (client.previewMode) Words.StarDemoSend.text else Words.StarSend.text)
        }
    }
}

@Composable
private fun StarHistoryView(client: MeshClient, id: Long, publicOnly: Boolean = false, initiallySent: Boolean = false) {
    var kind by rememberSaveable(initiallySent) { mutableStateOf(if (initiallySent) Words.StarSent else Words.StarReceived) }
    SchoolChoices(listOf(Words.StarReceived, Words.StarSent), kind, { it.text }) { kind = it }
    val sent = kind == Words.StarSent
    key(id, sent) {
        SchoolPage(50, { client.getStarHistory(id, sent, it) }, visible = { !publicOnly || it.mode == "PUBLIC" }) {
            val entry = it
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    GiftArt(client, entry.name, entry.image, entry.animation, Modifier.size(56.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(entry.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
                        entry.visiblePerson(sent)?.takeIf(String::isNotBlank)?.let { Text(it) }
                        entry.comment?.takeIf(String::isNotBlank)?.let { Text(it) }
                        entry.date?.let { Text(DateText.formatDateTime(it, UiLanguage.locale), style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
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
