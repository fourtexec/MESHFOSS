package ru.mesh.foss.feature.services

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.mesh.foss.R
import ru.mesh.foss.core.Words
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.*
import ru.mesh.foss.ui.*

@Composable
internal fun GiftCatalogue(client: MeshClient, profile: StarProfile, tier: Int, enabled: Boolean, choose: (SchoolGift) -> Unit) {
    SchoolLoad({ client.getGiftCatalogue() }) { gifts ->
        val visible = gifts.filter { matchesGiftTier(it.cost, tier) }
        LazyVerticalGrid(columns = GridCells.Adaptive(144.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current)) {
            if (visible.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Text(Words.NoData.text) }
            items(visible) { gift ->
                GlassCard {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GiftArt(client, gift.title, gift.image, gift.animation, Modifier.fillMaxWidth().height(64.dp))
                        Text(gift.title.orEmpty(), style = MaterialTheme.typography.titleMedium, minLines = 2,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(gift.description.orEmpty(), style = MaterialTheme.typography.bodySmall, minLines = 2,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(gift.cost?.let { "★ $it" } ?: "—", style = MaterialTheme.typography.labelLarge)
                        val funds = gift.cost != null && (profile.balance ?: -1) >= gift.cost
                        GlassTonalButton({ choose(gift) }, Modifier.fillMaxWidth().testTag("gift-buy-${gift.id}"), contentPadding = PaddingValues(4.dp),
                            enabled = enabled && funds && (gift.cost ?: -1) >= 0 && (gift.stock ?: 1) > 0 && !gift.id.isNullOrBlank()) {
                            Text(if (funds) Words.StarSend.text else Words.StarFunds.text, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GiftArt(client: MeshClient, title: String?, image: String?, animation: String?, modifier: Modifier) {
    var open by remember(client, image, animation) { mutableStateOf(false) }
    val url = image?.takeIf(String::isNotBlank) ?: animation
    val hasPreview = !url.isNullOrBlank()
    val bitmap by produceState<ImageBitmap?>(null, client, url) {
        value = null
        if (!url.isNullOrBlank()) {
            value = try {
                withContext(Dispatchers.IO) {
                    client.getSchoolImage(url).use { decodePhoto(it.byteStream(), 192).asImageBitmap() }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }
    val label = listOfNotNull(Words.StarViewGift.text, title).joinToString(" · ")
    val view = if (hasPreview) Modifier.clickable(role = Role.Button) { open = true }
        .semantics { contentDescription = label } else Modifier
    Surface(modifier, shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.tertiaryContainer) {
        Box(view, contentAlignment = Alignment.Center) {
            val art = bitmap
            if (art != null) Image(art, contentDescription = null, modifier = Modifier.fillMaxSize().padding(4.dp))
            else Icon(painterResource(R.drawable.ic_diary_gift), contentDescription = null, modifier = Modifier.size(32.dp))
        }
    }
    if (open) {
        AlertDialog(onDismissRequest = { open = false }, title = { Text(title.orEmpty()) }, text = {
            Box(Modifier.fillMaxWidth().height(192.dp), contentAlignment = Alignment.Center) {
                val fallback: @Composable () -> Unit = {
                    val still = bitmap
                    if (still != null) Image(still, contentDescription = null, modifier = Modifier.fillMaxSize())
                    else Icon(painterResource(R.drawable.ic_diary_gift), contentDescription = null, modifier = Modifier.size(64.dp))
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !animation.isNullOrBlank()) {
                    GiftAnimation(client, animation, fallback)
                } else fallback()
            }
        }, confirmButton = { TextButton({ open = false }) { Text(Words.Close.text) } })
    }
}
