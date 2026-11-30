package ru.mesh.foss.feature.settings

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.mesh.foss.ui.Design
import ru.mesh.foss.ui.LocalDesign
import java.io.File
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
internal fun AppearanceLayers(content: @Composable () -> Unit) {
    val appearance = LocalAppearance.current
    val liquid = LocalDesign.current == Design.LIQUID
    val backdrop = appearance.wallpaper != null || appearance.mode != WeatherMode.OFF
    val themedContent: @Composable () -> Unit = {
        if (backdrop) {
            Box(Modifier.fillMaxSize()) {
                if (!liquid) AppearanceBackdrop()
                content()
                if (appearance.overCards || appearance.mode == WeatherMode.HEADER) SeasonalEffect(appearance)
            }
        } else content()
    }
    val font = when (appearance.font) {
        AppFont.SYSTEM -> null
        AppFont.SERIF -> FontFamily.Serif
        AppFont.MONO -> FontFamily.Monospace
    }
    if (font != null) {
        val base = MaterialTheme.typography
        val type = remember(base, font) {
            base.copy(
                displayLarge = base.displayLarge.copy(fontFamily = font), displayMedium = base.displayMedium.copy(fontFamily = font),
                displaySmall = base.displaySmall.copy(fontFamily = font), headlineLarge = base.headlineLarge.copy(fontFamily = font),
                headlineMedium = base.headlineMedium.copy(fontFamily = font), headlineSmall = base.headlineSmall.copy(fontFamily = font),
                titleLarge = base.titleLarge.copy(fontFamily = font), titleMedium = base.titleMedium.copy(fontFamily = font),
                titleSmall = base.titleSmall.copy(fontFamily = font), bodyLarge = base.bodyLarge.copy(fontFamily = font),
                bodyMedium = base.bodyMedium.copy(fontFamily = font), bodySmall = base.bodySmall.copy(fontFamily = font),
                labelLarge = base.labelLarge.copy(fontFamily = font), labelMedium = base.labelMedium.copy(fontFamily = font),
                labelSmall = base.labelSmall.copy(fontFamily = font)
            )
        }
        MaterialTheme(typography = type, content = themedContent)
    } else themedContent()
}

@Composable
internal fun AppearanceBackdrop() {
    val appearance = LocalAppearance.current
    appearance.wallpaper?.let { Wallpaper(it, appearance.dim, appearance.blur) }
    if (!appearance.overCards && appearance.mode != WeatherMode.HEADER) SeasonalEffect(appearance)
}

@Composable
private fun Wallpaper(name: String, dim: Float, blur: Float) {
    val context = LocalContext.current
    val legacyRadius = if (Build.VERSION.SDK_INT < 31) blur else 0f
    val image by produceState<ImageBitmap?>(null, name, legacyRadius) {
        value = withContext(Dispatchers.IO) {
            val source = BitmapFactory.decodeFile(File(context.noBackupFilesDir, name).path) ?: return@withContext null
            val result = blurLegacyWallpaper(source, legacyRadius)
            if (result !== source) source.recycle()
            result.asImageBitmap()
        }
    }
    image?.let {
        Image(it, null, Modifier.fillMaxSize().then(if (blur > 0 && legacyRadius == 0f) Modifier.blur(blur.dp) else Modifier),
            contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
    }
}

private data class Particle(val x: Float, val y: Float, val size: Float)
private val particles = Random(491).let { seed -> List(150) { Particle(seed.nextFloat(), seed.nextFloat(), .45f + seed.nextFloat()) } }

@Composable
private fun SeasonalEffect(a: Appearance) {
    if (a.mode == WeatherMode.OFF) return
    val header = a.mode == WeatherMode.HEADER
    val custom = a.mode == WeatherMode.CUSTOM
    val count = when (a.mode) {
        WeatherMode.HEADER -> 20
        WeatherMode.BLIZZARD -> 100
        WeatherMode.CUSTOM -> a.count
        else -> 45
    }
    val speed = if (custom) a.speed else if (a.mode == WeatherMode.BLIZZARD) 100f else 48f
    val wind = if (custom) a.wind else if (a.mode == WeatherMode.BLIZZARD) 65f else 12f
    val scale = if (custom) a.size else 1f
    val time = rememberInfiniteTransition(label = "weather").animateFloat(0f, 1f,
        infiniteRepeatable(tween(120000, easing = LinearEasing)), label = "weatherTime")
    val tint = MaterialTheme.colorScheme.onBackground.copy(alpha = .38f)
    Canvas(if (header) Modifier.fillMaxWidth().height(94.dp) else Modifier.fillMaxSize()) {
        if (size.width <= 0 || size.height <= 0) return@Canvas
        val seconds = time.value * 120
        repeat(count) { i ->
            val p = particles[i]
            val drift = p.x * size.width + seconds * wind * density * p.size
            val x = ((drift % size.width) + size.width) % size.width
            val y = (p.y * size.height + seconds * speed * density * p.size) % size.height
            val r = scale * p.size * density
            when (a.shape) {
                WeatherShape.DOTS -> drawCircle(tint, r * 1.7f, Offset(x, y))
                WeatherShape.RAIN -> drawLine(tint, Offset(x, y), Offset(x + r, y + r * 7), r)
                WeatherShape.SNOW -> repeat(3) { angle ->
                    val delta = Offset(cos(angle * Math.PI / 3).toFloat(), sin(angle * Math.PI / 3).toFloat()) * (r * 3)
                    drawLine(tint, Offset(x, y) - delta, Offset(x, y) + delta, r)
                }
            }
        }
    }
}
