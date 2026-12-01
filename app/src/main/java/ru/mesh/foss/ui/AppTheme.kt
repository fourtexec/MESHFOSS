package ru.mesh.foss.ui

import ru.mesh.foss.core.*

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color

/**
 * Система оформления приложения.
 *
 * Палитры хранятся в настройках ключом `theme_id`, пользовательская тема — строкой
 * `theme_colors` вида `АКЦЕНТ,ФОН,ПОВЕРХНОСТЬ` (HEX без решётки). Идентификаторы
 * совпадают с desktop/desktop-версией, чтобы настройки переносились между клиентами.
 */
object AppTheme {
    const val DEFAULT_ID = "midnight"
    const val EXPRESSIVE_ID = "expressive"

    fun resolvedId(saved: String?, design: String) = saved ?: if (design == Design.PLAIN) EXPRESSIVE_ID else DEFAULT_ID

    /** Порядок вариантов в списке настроек. */
    val ids = listOf(EXPRESSIVE_ID, "midnight", "nebula", "ocean", "forest", "sunset", "light", "lavender", "amber", "glacier", "sakura", "graphite", "amoled", "dynamic", "custom")

    /** Соответствие «встроенный id → тройка цветов (акцент, фон, поверхность)». */
    private val palettes = mapOf(
        // «Туманность» — тёмно-фиолетовая палитра под стеклянный стиль.
        "nebula" to Triple(0xFFC4B5FD, 0xFF0B0818, 0xFF1C1633),
        "midnight" to Triple(0xFFD1D5DB, 0xFF10131A, 0xFF1B2130),
        "ocean" to Triple(0xFF67E8F9, 0xFF071923, 0xFF102A3A),
        "forest" to Triple(0xFF86EFAC, 0xFF0D1B16, 0xFF183126),
        "sunset" to Triple(0xFFFDA4AF, 0xFF211318, 0xFF352027),
        "lavender" to Triple(0xFFCFBAFF, 0xFF1C182B, 0xFF312842),
        "amber" to Triple(0xFFFFD17B, 0xFF211B10, 0xFF39301D),
        "glacier" to Triple(0xFF005F80, 0xFFE7F8FF, 0xFFF8FCFF),
        "sakura" to Triple(0xFF993853, 0xFFFCEEF4, 0xFFFFF8FB),
        "graphite" to Triple(0xFFD1D5DB, 0xFF141517, 0xFF2B2D31),
        // Чёрно-синий AMOLED: пиксели фона выключены, акценты — синие.
        "amoled" to Triple(0xFF8AB4FF, 0xFF000000, 0xFF000000),
        "light" to Triple(0xFF2563EB, 0xFFF5F7FB, 0xFFFFFFFF)
    )

    /** Цветовая схема Material 3 по id темы и (для `custom`) строке пользовательских цветов. */
    fun colors(id: String, custom: String?, dark: Boolean = false): ColorScheme {
        if (id == EXPRESSIVE_ID) return expressiveColors(dark)
        val palette = if (id == "custom" && !custom.isNullOrBlank()) {
            parseCustom(custom) ?: palettes.getValue(DEFAULT_ID)
        } else {
            palettes[id] ?: palettes.getValue(DEFAULT_ID)
        }
        val primary = Color(palette.first)
        val background = Color(palette.second)
        val surface = Color(palette.third)
        if (id == "amoled") {
            // Тема всегда тёмная: фон и основные поверхности — чистый чёрный.
            // Контейнеры остаются почти чёрными с холодным синим подтоном,
            // чтобы карточки и док читались без серой «AMOLED-дымки».
            return darkColorScheme(
                primary = primary,
                onPrimary = Color(0xFF001A41),
                primaryContainer = Color(0xFF16305B),
                onPrimaryContainer = Color(0xFFD9E5FF),
                secondary = Color(0xFF9EC1FF),
                onSecondary = Color(0xFF001A41),
                secondaryContainer = Color(0xFF10233F),
                onSecondaryContainer = Color(0xFFD9E5FF),
                tertiary = Color(0xFF67E8F9),
                onTertiary = Color(0xFF00363D),
                tertiaryContainer = Color(0xFF0B3A42),
                onTertiaryContainer = Color(0xFFB8F4FF),
                error = Color(0xFFFFB4AB),
                onError = Color(0xFF690005),
                errorContainer = Color(0xFF93000A),
                onErrorContainer = Color(0xFFFFDAD6),
                background = Color.Black,
                onBackground = Color(0xFFE6EDF8),
                surface = Color.Black,
                onSurface = Color(0xFFE6EDF8),
                surfaceVariant = Color(0xFF121C2B),
                onSurfaceVariant = Color(0xFFA9B7CC),
                outline = Color(0xFF3A4A66),
                outlineVariant = Color(0xFF1B293D),
                surfaceTint = primary,
                inverseSurface = Color(0xFFE6EDF8),
                inverseOnSurface = Color(0xFF0B1220),
                inversePrimary = Color(0xFF2456A6),
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color(0xFF050A12),
                surfaceContainer = Color(0xFF070D18),
                surfaceContainerHigh = Color(0xFF0B1526),
                surfaceContainerHighest = Color(0xFF101D33),
            )
        }
        if (id == "nebula") {
            return darkColorScheme(
                primary = primary,
                onPrimary = Color(0xFF1E1240),
                primaryContainer = Color(0xFF4C2F9E),
                onPrimaryContainer = Color(0xFFEDE7FF),
                secondary = Color(0xFFA5B4FC),
                secondaryContainer = Color(0xFF3A2D78),
                onSecondaryContainer = Color(0xFFEDE7FF),
                tertiary = Color(0xFFF0ABFC),
                background = background,
                surface = surface,
                onBackground = Color(0xFFEDEBF7),
                onSurface = Color(0xFFEDEBF7),
                onSurfaceVariant = Color(0xFFB9B3D1),
                outline = Color(0xFF8B84A8)
            )
        }
        fun ink(color: Color) = if (color.luminance() > .179f) Color.Black else Color.White
        val base = if (background.luminance() > .179f) lightColorScheme() else darkColorScheme()
        val container = lerp(surface, primary, .22f)
        return base.copy(
            primary = primary, onPrimary = ink(primary),
            primaryContainer = container, onPrimaryContainer = ink(container),
            secondaryContainer = container, onSecondaryContainer = ink(container),
            background = background, onBackground = ink(background),
            surface = surface, onSurface = ink(surface),
            onSurfaceVariant = lerp(ink(surface), surface, .22f),
            surfaceContainerLow = lerp(background, surface, .8f),
            surfaceContainer = surface,
            surfaceContainerHigh = lerp(surface, primary, .09f),
            surfaceContainerHighest = lerp(surface, primary, .14f)
        )
    }

    /** `"67E8F9,071923,102A3A"` → Triple. Неверный формат → null (палитра по умолчанию). */
    fun validCustom(value: String) = parseCustom(value) != null

    private fun parseCustom(value: String): Triple<Long, Long, Long>? = runCatching {
        val parts = value.split(",").map { it.trim().removePrefix("#").also { require(it.length == 6) }.toLong(16) or 0xFF000000L }
        if (parts.size != 3) null else Triple(parts[0], parts[1], parts[2])
    }.getOrNull()

    /** Человекочитаемое имя темы для настроек. */
    private fun expressiveColors(dark: Boolean): ColorScheme {
        val base = if (dark) darkColorScheme() else lightColorScheme()
        fun tone(light: Long, night: Long) = Color(if (dark) night else light)
        val primary = tone(0xFF6740A2, 0xFFD4B8FF)
        val surface = tone(0xFFFCF8FF, 0xFF17131C)
        val ink = tone(0xFF211B2A, 0xFFEAE2EE)
        return base.copy(
            primary = primary, onPrimary = tone(0xFFFFFFFF, 0xFF391D64),
            primaryContainer = tone(0xFFEADDFF, 0xFF4B326C), onPrimaryContainer = tone(0xFF3C1F67, 0xFFF5EAFF),
            secondary = tone(0xFF665174, 0xFFDBC0EB), onSecondary = tone(0xFFFFFFFF, 0xFF382842),
            secondaryContainer = tone(0xFFE4D8F4, 0xFF503C62), onSecondaryContainer = tone(0xFF49365C, 0xFFEFDCFF),
            tertiary = tone(0xFF4B642E, 0xFFB4D484), onTertiary = tone(0xFFFFFFFF, 0xFF233610),
            tertiaryContainer = tone(0xFFD3EC9F, 0xFF344921), onTertiaryContainer = tone(0xFF263C10, 0xFFD1ECA0),
            background = surface, onBackground = ink, surface = surface, onSurface = ink,
            surfaceContainerLowest = tone(0xFFFFFFFF, 0xFF120F16), surfaceContainerLow = tone(0xFFF4EEF9, 0xFF211C26),
            surfaceContainer = tone(0xFFF0EAF6, 0xFF27222D), surfaceContainerHigh = tone(0xFFEAE2F0, 0xFF332C39),
            surfaceContainerHighest = tone(0xFFE4DDEB, 0xFF3D3543), surfaceVariant = tone(0xFFE9E1F0, 0xFF433A4B),
            onSurfaceVariant = tone(0xFF605967, 0xFFC7BDCE), outline = tone(0xFF786F7F, 0xFF998D9F),
            outlineVariant = tone(0xFFCEC4D4, 0xFF514858), surfaceTint = primary,
            surfaceBright = tone(0xFFFCF8FF, 0xFF403948), surfaceDim = tone(0xFFE0D9E5, 0xFF17131C),
            inverseSurface = tone(0xFF332C39, 0xFFEAE2EE), inverseOnSurface = tone(0xFFF5EFFA, 0xFF332C39),
            inversePrimary = tone(0xFFD4B8FF, 0xFF6740A2)
        )
    }

    fun label(id: String, customName: String = Words.MyTheme.text): String = when (id) {
        EXPRESSIVE_ID -> Words.ExpressivePalette.text
        "nebula" -> Words.Nebula.text
        "midnight" -> Words.Midnight.text
        "ocean" -> Words.Ocean.text
        "forest" -> Words.Forest.text
        "sunset" -> Words.Sunset.text
        "lavender" -> Words.Lavender.text
        "amber" -> Words.Amber.text
        "glacier" -> Words.Glacier.text
        "sakura" -> Words.CherryBlossom.text
        "graphite" -> Words.Graphite.text
        "amoled" -> Words.Amoled.text
        "light" -> Words.Light.text
        "dynamic" -> Words.SystemColours.text
        "custom" -> customName.ifBlank { Words.MyTheme.text }
        else -> id
    }
}

/** Применение темы из настроек: сохраняет id и перечитывает цвета. */
val LocalAppTheme = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Смена языка из настроек. */
val LocalAppLanguageSetter = staticCompositionLocalOf<(String) -> Unit> { {} }
