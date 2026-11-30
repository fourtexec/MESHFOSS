package ru.mesh.foss.feature.settings

import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.mesh.foss.BuildConfig
import ru.mesh.foss.core.VersionTaps
import ru.mesh.foss.core.Words
import ru.mesh.foss.ui.ExpressiveSectionHeader
import ru.mesh.foss.ui.GlassCard
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun AboutApp() {
    val taps = remember { VersionTaps() }
    var expanded by remember { mutableStateOf(false) }
    val links = LocalUriHandler.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            ExpressiveSectionHeader(title = Words.AboutApp.text)
            Text(
                Words.AppBuild(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                modifier = Modifier.fillMaxWidth().clickable { if (taps.tap(SystemClock.elapsedRealtime())) expanded = true }
                    .padding(vertical = 12.dp),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                Words.ExpressiveCredit.text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { runCatching { links.openUri("https://github.com/ametistik1337/mesh_expressive") } }
                    .padding(vertical = 8.dp)
            )
        }
    }
    if (expanded) VersionArtwork { expanded = false }
}

@Composable
private fun VersionArtwork(close: () -> Unit) {
    var position by remember { mutableIntStateOf(0) }
    val resolver = LocalContext.current.contentResolver
    val reducedMotion = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    val phase by animateFloatAsState(
        targetValue = position.toFloat(),
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 650),
        label = "version-art"
    )
    val colors = MaterialTheme.colorScheme
    val petals = listOf(colors.primary, colors.secondary, colors.tertiary)
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(colors.surface), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().clickable(role = Role.Button, onClickLabel = Words.ChangeColors.text) { position++ }) {
                val radius = size.minDimension * 0.41f
                val rotation = phase * PI / 7
                for (i in 0 until 12) {
                    val angle = rotation + i * PI / 6
                    val length = radius * (0.50f + 0.07f * cos(phase + i).toFloat())
                    val point = Offset(center.x + length * cos(angle).toFloat(), center.y + length * sin(angle).toFloat())
                    val color = petals[(i + position) % petals.size]
                    drawCircle(color.copy(alpha = 0.16f), radius * 0.43f, point)
                    drawCircle(color.copy(alpha = 0.85f), radius * 0.43f, point, style = Stroke(width = 1.5.dp.toPx()))
                }
                drawCircle(colors.primaryContainer, radius * 0.15f)
                drawCircle(colors.primary, radius * 0.06f)
            }
            TextButton(onClick = close, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)) {
                Text(Words.Close.text)
            }
        }
    }
}
