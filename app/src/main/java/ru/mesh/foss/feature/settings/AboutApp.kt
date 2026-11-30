package ru.mesh.foss.feature.settings

import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.mesh.foss.BuildConfig
import ru.mesh.foss.core.VersionTaps
import ru.mesh.foss.core.Words
import ru.mesh.foss.ui.ExpressiveSectionHeader
import ru.mesh.foss.ui.GlassCard
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun AboutApp() {
    val taps = remember { VersionTaps() }
    var expanded by rememberSaveable { mutableStateOf(false) }
    fun versionTap(uptime: Long) {
        if (taps.tap(uptime)) expanded = true
    }
    val links = LocalUriHandler.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            ExpressiveSectionHeader(title = Words.AboutApp.text)
            Box(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        onClick { versionTap(SystemClock.uptimeMillis()); true }
                    }
                    .onKeyEvent { event ->
                        if (event.key !in listOf(Key.Enter, Key.NumPadEnter, Key.DirectionCenter, Key.Spacebar)) false
                        else {
                            if (event.type == KeyEventType.KeyUp) versionTap(SystemClock.uptimeMillis())
                            true
                        }
                    }
                    .focusable()
                    .pointerInput(taps) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val up = waitForUpOrCancellation()
                            if (up != null && (up.position - down.position).getDistance() <= viewConfiguration.touchSlop) {
                                up.consume()
                                versionTap(up.uptimeMillis)
                            }
                        }
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(Words.AppBuild(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    style = MaterialTheme.typography.bodyLarge)
            }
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
    var position by rememberSaveable { mutableIntStateOf(0) }
    val resolver = LocalContext.current.contentResolver
    val reducedMotion = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    val phase by animateFloatAsState(
        targetValue = position.toFloat(),
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 850),
        label = "version-art"
    )
    val colors = MaterialTheme.colorScheme
    val pigments = listOf(colors.primary, colors.tertiary, colors.secondary)
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().testTag("build-artwork").background(colors.surfaceContainerLowest), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()
                .semantics { contentDescription = "MESHFOSS" }
                .clickable(role = Role.Button, onClickLabel = Words.ChangeColors.text) { position++ }) {
                val r = size.minDimension * 0.39f
                val step = floor(phase).toInt()
                fun ink(offset: Int) = lerp(pigments[(step + offset) % pigments.size],
                    pigments[(step + offset + 1) % pigments.size], phase - step)
                val accent = ink(0)
                val paper = colors.surfaceContainerLowest
                drawRect(Brush.radialGradient(listOf(accent.copy(alpha = 0.19f), Color.Transparent), center, r * 2f))
                val grid = 24.dp.toPx()
                var x = center.x % grid
                while (x <= size.width) {
                    var y = center.y % grid
                    while (y <= size.height) {
                        drawCircle(colors.onSurface.copy(alpha = 0.13f), 0.8.dp.toPx(), Offset(x, y))
                        y += grid
                    }
                    x += grid
                }
                translate(center.x, center.y) {
                    fun orbit(angle: Double, distance: Float) = Offset(
                        cos(angle).toFloat() * distance, sin(angle).toFloat() * distance)
                    for (ring in 0..1) {
                        drawCircle(accent.copy(alpha = 0.25f), r * (1.01f + ring * 0.12f),
                            Offset.Zero, style = Stroke(width = 1.dp.toPx()))
                    }
                    repeat(10) { i ->
                        val angle = (i * 36 + phase * 14) * PI / 180
                        val point = orbit(angle, r * if (i % 2 == 0) 1.13f else 1.01f)
                        if (i % 3 == 0) drawSpark(point, r * 0.052f, ink(i % 3))
                        else drawCircle(ink(i % 3), r * 0.023f, point)
                    }
                    // Three solid, independently turning layers give the print its folded edges.
                    for (layer in 0..2) {
                        val radius = r * (0.94f - 0.14f * layer)
                        val path = Path()
                        for (i in 0..240) {
                            val angle = i * 2 * PI / 240
                            val ripple = cos(8 * angle + phase * (if (layer % 2 == 0) 1.0 else -1.0) + layer * 1.9)
                            val point = orbit(angle, radius * (0.89f + 0.11f * ripple.toFloat()))
                            if (i == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
                        }
                        path.close()
                        val tone = when (layer) {
                            0 -> lerp(paper, accent, 0.42f)
                            1 -> ink(1)
                            else -> accent
                        }
                        drawPath(path, tone)
                        drawPath(path, paper.copy(alpha = 0.36f), style = Stroke(1.dp.toPx()))
                    }
                    rotate(-7f + 5f * sin(phase).toFloat(), Offset.Zero) {
                        // A little open exercise book at the centre.
                        for (side in listOf(-1f, 1f)) {
                            val w = r * side
                            val page = Path().apply {
                                moveTo(0f, -r * 0.16f)
                                quadraticBezierTo(w * 0.14f, -r * 0.27f, w * 0.33f, -r * 0.21f)
                                lineTo(w * 0.33f, r * 0.18f)
                                quadraticBezierTo(w * 0.13f, r * 0.12f, 0f, r * 0.23f)
                                close()
                            }
                            drawPath(page, if (side > 0) paper else lerp(paper, accent, 0.16f))
                            repeat(3) { line ->
                                val y = (-0.10f + line * 0.075f) * r
                                val rule = Path().apply {
                                    moveTo(w * 0.07f, y)
                                    quadraticBezierTo(w * 0.15f, y - 0.05f * r, w * 0.26f, y - 0.035f * r)
                                }
                                drawPath(rule, accent.copy(alpha = 0.65f), style = Stroke(r * 0.012f))
                            }
                        }
                    }
                    drawSpark(Offset(r * 0.26f, -r * 0.37f), r * 0.065f, paper)
                }
            }
            TextButton(onClick = close, shape = CircleShape,
                modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(12.dp)) {
                Text(Words.Close.text)
            }
            Text(BuildConfig.VERSION_NAME.substringBefore('-'),
                modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(24.dp),
                style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant)
        }
    }
}

private fun DrawScope.drawSpark(at: Offset, radius: Float, color: Color) {
    val star = Path()
    repeat(8) { i ->
        val angle = i * PI / 4
        val length = if (i % 2 == 0) radius else radius * 0.27f
        val x = at.x + length * cos(angle).toFloat()
        val y = at.y + length * sin(angle).toFloat()
        if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
    }
    star.close()
    drawPath(star, color)
}
