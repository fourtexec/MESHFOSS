package ru.mesh.foss.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.mesh.foss.app.NavTabs
import ru.mesh.foss.core.Words
import ru.mesh.foss.ui.*
import java.io.File
import kotlin.math.roundToInt

@Composable
internal fun ExpressiveAppearanceSettings() {
    val value = LocalAppearance.current
    val change = LocalChangeAppearance.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var importing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importing = true
            failed = false
            scope.launch {
                var pending: File? = null
                try {
                    val name = withContext(Dispatchers.IO) {
                        importWallpaper(context, uri).also { pending = it }.name
                    }
                    change { it.copy(wallpaper = name) }
                    pending = null
                    value.wallpaper?.let { File(context.noBackupFilesDir, it).delete() }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    failed = true
                } finally {
                    pending?.delete()
                    importing = false
                }
            }
        }
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ExpressiveSectionHeader(title = Words.AppWallpaper.text)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton({ picker.launch(arrayOf("image/*")) }, enabled = !importing) { Text(Words.PickWallpaper.text) }
                if (value.wallpaper != null) TextButton({
                    change { it.copy(wallpaper = null) }
                    File(context.noBackupFilesDir, value.wallpaper).delete()
                }, enabled = !importing) { Text(Words.RemoveWallpaper.text) }
            }
            if (failed) Text(Words.InvalidWallpaper.text, color = MaterialTheme.colorScheme.error)
            if (value.wallpaper != null) {
                AppearanceSlider(Words.WallpaperDim, value.dim, 0f..0.9f, { "${(it * 100).roundToInt()}%" }) { n -> change { it.copy(dim = n) } }
                AppearanceSlider(Words.WallpaperBlur, value.blur, 0f..32f, { "${it.roundToInt()} dp" }) { n -> change { it.copy(blur = n) } }
                if (LocalDesign.current == Design.PLAIN) {
                    AppearanceSlider(Words.CardOpacity, value.cardOpacity, .4f..1f, { "${(it * 100).roundToInt()}%" }) { n -> change { it.copy(cardOpacity = n) } }
                }
            }
            LauncherIconSettings()
            ExpressiveSectionHeader(title = Words.AppTypeface.text)
            AppearanceChoices(AppFont.entries, value.font, { it.label.text }) { f -> change { it.copy(font = f) } }
            ExpressiveSectionHeader(title = Words.StartingTab.text)
            AppearanceChoices(NavTabs.ALL, value.startTab, NavTabs::label) { tab -> change { it.copy(startTab = tab) } }
        }
    }
    Spacer(Modifier.height(8.dp))
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ExpressiveSectionHeader(title = Words.SeasonalEffects.text)
            AppearanceChoices(WeatherMode.entries, value.mode, { it.label.text }) { m -> change { it.copy(mode = m) } }
            if (value.mode != WeatherMode.OFF) {
                AppearanceChoices(WeatherShape.entries, value.shape, { it.label.text }) { s -> change { it.copy(shape = s) } }
                if (value.mode != WeatherMode.HEADER) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Words.WeatherFront.text, Modifier.weight(1f))
                    GlassSwitch(value.overCards, { on -> change { it.copy(overCards = on) } })
                }
                if (value.mode == WeatherMode.CUSTOM) {
                    AppearanceSlider(Words.WeatherCount, value.count.toFloat(), 10f..150f) { n -> change { it.copy(count = n.roundToInt()) } }
                    AppearanceSlider(Words.WeatherSpeed, value.speed, 15f..180f) { n -> change { it.copy(speed = n) } }
                    AppearanceSlider(Words.WeatherWind, value.wind, -100f..100f) { n -> change { it.copy(wind = n) } }
                    AppearanceSlider(Words.WeatherSize, value.size, .5f..2f, { "${(it * 100).roundToInt()}%" }) { n -> change { it.copy(size = n) } }
                }
            }
        }
    }
}

@Composable
private fun AppearanceSlider(title: Words, value: Float, range: ClosedFloatingPointRange<Float>,
                             display: (Float) -> String = { it.roundToInt().toString() }, save: (Float) -> Unit) {
    var draft by remember(value) { mutableFloatStateOf(value) }
    Text("${title.text} · ${display(draft)}")
    Slider(value = draft, onValueChange = { draft = it }, valueRange = range, onValueChangeFinished = { save(draft) })
}

@Composable
private fun <T> AppearanceChoices(options: List<T>, selected: T, label: (T) -> String, choose: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option -> GlassFilterChip(selected == option, { choose(option) }, { Text(label(option)) }) }
    }
}
