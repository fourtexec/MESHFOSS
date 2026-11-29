package ru.mesh.foss.linux

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Три стиля интерфейса Linux-клиента. */
object LinuxDesign {
    const val PLAIN = "plain"
    const val GLASS = "glass"
    const val LIQUID = "liquid"
    const val DEFAULT = LIQUID

    val all: List<Pair<String, String>> = listOf(
        PLAIN to "Простой",
        GLASS to "Стекло",
        LIQUID to "Жидкое стекло",
    )
}

val LocalLinuxDesign = staticCompositionLocalOf { LinuxDesign.DEFAULT }

/** Акцентная палитра: кнопки, выделение и свечения фона. */
data class LinuxAccent(
    val id: String,
    val name: String,
    val primary: Color,
    val secondary: Color,
    val glowA: Color,
    val glowB: Color,
)

object LinuxAccents {
    const val DEFAULT = "blue"

    val all: List<LinuxAccent> = listOf(
        LinuxAccent("blue", "Синий", Color(0xFF8AB4F8), Color(0xFF9DD2C0), Color(0xFF7C3AED), Color(0xFF4F46E5)),
        LinuxAccent("violet", "Фиолетовый", Color(0xFFB79CFF), Color(0xFFF0A6CA), Color(0xFF7C3AED), Color(0xFFDB2777)),
        LinuxAccent("emerald", "Изумрудный", Color(0xFF7EE2B8), Color(0xFF9DD2C0), Color(0xFF059669), Color(0xFF0E7490)),
        LinuxAccent("amber", "Янтарный", Color(0xFFFFC46B), Color(0xFFFF9E7A), Color(0xFFB45309), Color(0xFF9A3412)),
        LinuxAccent("rose", "Розовый", Color(0xFFFF9EC4), Color(0xFFFFB4AB), Color(0xFFBE185D), Color(0xFF7C3AED)),
        LinuxAccent("ice", "Ледяной", Color(0xFF8FD8FF), Color(0xFFB9C7FF), Color(0xFF0284C7), Color(0xFF4F46E5)),
    )

    fun byId(id: String?): LinuxAccent =
        all.firstOrNull { it.id == id } ?: all.first { it.id == DEFAULT }
}

private val Background = Color(0xFF0B0F1A)
private val SurfaceDark = Color(0xFF111827)

private fun blend(a: Color, b: Color, t: Float): Color = Color(
    red = a.red * t + b.red * (1f - t),
    green = a.green * t + b.green * (1f - t),
    blue = a.blue * t + b.blue * (1f - t),
    alpha = 1f,
)

private fun linuxScheme(design: String, accent: LinuxAccent): androidx.compose.material3.ColorScheme {
    val base = darkColorScheme(
        primary = accent.primary,
        onPrimary = Color(0xFF06121F),
        primaryContainer = blend(accent.primary, Background, 0.30f),
        onPrimaryContainer = Color(0xFFF4F7FF),
        secondary = accent.secondary,
        onSecondary = Color(0xFF06201A),
        secondaryContainer = blend(accent.secondary, Background, 0.28f),
        onSecondaryContainer = Color(0xFFF0FFF9),
        tertiary = accent.secondary,
        onTertiary = Color(0xFF06201A),
        background = Background,
        onBackground = Color(0xFFE5E7EB),
        surface = SurfaceDark,
        onSurface = Color(0xFFE5E7EB),
        surfaceVariant = Color(0xFF1E293B),
        onSurfaceVariant = Color(0xFF9CA3AF),
        outline = Color(0xFF3B4A63),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
    )
    if (design == LinuxDesign.PLAIN) return base
    // Стеклянные стили: контейнеры полупрозрачные, фон рисует [LinuxBackdrop].
    return base.copy(
        surface = SurfaceDark.copy(alpha = 0.72f),
        surfaceVariant = Color(0xFF1E293B).copy(alpha = 0.64f),
        surfaceContainer = SurfaceDark.copy(alpha = 0.72f),
        surfaceContainerHigh = Color(0xFF1E293B).copy(alpha = 0.72f),
        surfaceContainerLow = Color(0xFF0F172A).copy(alpha = 0.62f),
        surfaceContainerLowest = Background.copy(alpha = 0.55f),
        surfaceContainerHighest = Color(0xFF243247).copy(alpha = 0.78f),
    )
}

/** Фон стеклянных стилей: базовый градиент и мягкие свечения. */
@Composable
private fun LinuxBackdrop(
    design: String,
    accent: LinuxAccent,
    content: @Composable () -> Unit,
) {
    if (design == LinuxDesign.PLAIN) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
        return
    }
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(
                Brush.verticalGradient(
                    listOf(Background, Color(0xFF101827), Background)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.glowA.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.10f),
                    radius = size.minDimension * 0.9f,
                ),
                radius = size.minDimension * 0.9f,
                center = Offset(size.width * 0.18f, size.height * 0.10f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.primary.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.30f),
                    radius = size.minDimension * 0.8f,
                ),
                radius = size.minDimension * 0.8f,
                center = Offset(size.width * 0.85f, size.height * 0.30f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.glowB.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.55f, size.height * 0.95f),
                    radius = size.minDimension * 0.85f,
                ),
                radius = size.minDimension * 0.85f,
                center = Offset(size.width * 0.55f, size.height * 0.95f),
            )
        },
    ) {
        // Без Surface у стеклянных стилей LocalContentColor остаётся чёрным:
        // заголовки и подписи вне карточек становились невидимыми на тёмном фоне.
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            content = content,
        )
    }
}

@Composable
fun MeshLinuxTheme(
    design: String = LinuxDesign.DEFAULT,
    accentId: String = LinuxAccents.DEFAULT,
    content: @Composable () -> Unit,
) {
    val accent = LinuxAccents.byId(accentId)
    MaterialTheme(
        colorScheme = linuxScheme(design, accent),
        shapes = MaterialTheme.shapes.copy(
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp),
        ),
    ) {
        CompositionLocalProvider(LocalLinuxDesign provides design) {
            LinuxBackdrop(design, accent, content)
        }
    }
}

/** Кружок выбранного цвета + название: выбор акцентной палитры. */
@Composable
fun AccentChip(accent: LinuxAccent, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        onClick = onClick,
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(14.dp).background(accent.primary, CircleShape))
            Text(
                accent.name,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
fun Panel(
    title: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val design = LocalLinuxDesign.current
    val border = if (design == LinuxDesign.LIQUID) {
        BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    Color.Transparent,
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                )
            ),
        )
    } else if (design == LinuxDesign.GLASS) {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    } else {
        null
    }
    val clickable = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }
    Card(
        modifier = clickable.fillMaxWidth(),
        border = border,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!title.isNullOrBlank()) {
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
fun LoadingBox(text: String = "Загрузка…") {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onRetry) { Text("Повторить") }
    }
}

@Composable
fun LabeledValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value)
    }
}

@Composable
fun Chip(text: String, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        onClick = onClick ?: {},
        enabled = onClick != null,
    ) {
        Text(
            text,
            Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ------------------------------------------------------------------ JSON ----

fun JSONObject.str(key: String): String {
    val value = optString(key)
    return if (value.isBlank() || value == "null") "" else value
}

fun JSONObject.num(key: String): Double? =
    if (!has(key) || isNull(key)) null else optDouble(key)

fun JSONObject.intOrNull(key: String): Int? =
    if (!has(key) || isNull(key)) null else optInt(key)

fun JSONObject.bool(key: String): Boolean = optBoolean(key, false)

fun JSONArray.objects(): List<JSONObject> =
    (0 until length()).mapNotNull { optJSONObject(it) }

fun fmt(value: Any?): String = when (value) {
    null, JSONObject.NULL -> "—"
    is Double -> if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.2f", value)
    is Number -> value.toString()
    is String -> value.takeIf { it.isNotBlank() } ?: "—"
    else -> value.toString()
}

fun JSONObject.numberText(key: String): String = fmt(num(key))

fun JSONObject.optText(key: String): String = str(key).ifBlank { "—" }

fun String?.ifBlankDash(): String = if (this.isNullOrBlank()) "—" else this

fun humanDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "—"
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso.take(10)) ?: return iso
        SimpleDateFormat("d MMM, EEEE", Locale.forLanguageTag(ru.mesh.foss.core.Lang.code)).format(parsed)
    }.getOrDefault(iso)
}

/** "2026-11-30" → "Понедельник, 30 ноября" (для заголовков дней в ДЗ). */
fun weekdayDate(iso: String): String {
    if (iso.isBlank()) return "Без срока"
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso.take(10)) ?: return iso
        val text = SimpleDateFormat("EEEE, dd MMMM", Locale("ru")).format(parsed)
        text.replaceFirstChar { it.titlecase(Locale("ru")) }
    }.getOrDefault(iso)
}

/** "2026-11-27" → "пятница, 27 ноября 2026" (заголовок дня в оценках). */
fun fullDateRu(iso: String): String {
    if (iso.isBlank()) return "Без даты"
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso.take(10)) ?: return iso
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale("ru")).format(parsed)
    }.getOrDefault(iso)
}

/** Оранжевая метка «не выполнено», как в дневнике. */
val StatusPending = Color(0xFFFFB86B)

/** Русские плюралы: 1 материал, 2 материала, 5 материалов. */
fun plural(n: Int, one: String, few: String, many: String): String {
    val mod100 = n % 100
    val mod10 = n % 10
    return when {
        mod100 in 11..14 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
}

/** "1 материал к ДЗ", "18 материалов к ДЗ". */
fun materialsLabel(count: Int): String =
    "$count ${plural(count, "материал", "материала", "материалов")} к ДЗ"

/** Понедельник недели, в которую попадает дата. */
fun mondayOf(iso: String): String {
    val calendar = ru.mesh.foss.core.MeshCore.parseIso(iso)
    val shift = (calendar.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7
    return ru.mesh.foss.core.MeshCore.addDays(iso, -shift)
}

fun nowText(): String =
    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
