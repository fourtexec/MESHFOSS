package ru.mesh.foss.feature.settings

import android.content.SharedPreferences
import androidx.compose.runtime.*
import ru.mesh.foss.app.NavTabs
import ru.mesh.foss.core.Words

internal enum class WeatherMode(val label: Words) {
    OFF(Words.WeatherNone), HEADER(Words.WeatherHeader), BACKGROUND(Words.WeatherBackground),
    BLIZZARD(Words.WeatherBlizzard), CUSTOM(Words.WeatherCustom)
}
internal enum class WeatherShape(val label: Words) {
    DOTS(Words.WeatherDots), SNOW(Words.WeatherSnow), RAIN(Words.WeatherRain)
}
internal enum class AppFont(val label: Words) {
    SYSTEM(Words.SystemTypeface), SERIF(Words.SerifTypeface), MONO(Words.MonoTypeface)
}

internal data class Appearance(
    val wallpaper: String? = null,
    val dim: Float = .35f,
    val blur: Float = 0f,
    val cardOpacity: Float = 1f,
    val font: AppFont = AppFont.SYSTEM,
    val mode: WeatherMode = WeatherMode.OFF,
    val shape: WeatherShape = WeatherShape.SNOW,
    val overCards: Boolean = false,
    val count: Int = 55,
    val speed: Float = 55f,
    val wind: Float = 15f,
    val size: Float = 1f,
    val startTab: String = "dashboard",
) {
    fun sanitized() = copy(
        wallpaper = wallpaper?.takeIf { WALLPAPER.matches(it) },
        dim = dim.bounded(0f, .9f, .35f), blur = blur.bounded(0f, 32f, 0f),
        cardOpacity = cardOpacity.bounded(.4f, 1f, 1f), count = count.coerceIn(10, 150),
        speed = speed.bounded(15f, 180f, 55f), wind = wind.bounded(-100f, 100f, 15f),
        size = size.bounded(.5f, 2f, 1f), startTab = startTab.takeIf { it in NavTabs.ALL } ?: "dashboard"
    )

    fun save(prefs: SharedPreferences) {
        prefs.edit().putString("wallpaper_file", wallpaper).putFloat("wallpaper_dim", dim)
            .putFloat("wallpaper_blur", blur).putFloat("wallpaper_card_opacity", cardOpacity)
            .putString("app_typeface", font.name).putString("weather_mode", mode.name)
            .putString("weather_shape", shape.name).putBoolean("weather_front", overCards)
            .putInt("weather_count", count).putFloat("weather_speed", speed).putFloat("weather_wind", wind)
            .putFloat("weather_size", size).putString("start_tab", startTab).apply()
    }

    companion object {
        private val WALLPAPER = Regex("wallpaper_[0-9a-f-]{36}\\.jpg")
        fun load(prefs: SharedPreferences) = Appearance(
            wallpaper = prefs.getString("wallpaper_file", null), dim = prefs.getFloat("wallpaper_dim", .35f),
            blur = prefs.getFloat("wallpaper_blur", 0f), cardOpacity = prefs.getFloat("wallpaper_card_opacity", 1f),
            font = AppFont.entries.find { it.name == prefs.getString("app_typeface", null) } ?: AppFont.SYSTEM,
            mode = WeatherMode.entries.find { it.name == prefs.getString("weather_mode", null) } ?: WeatherMode.OFF,
            shape = WeatherShape.entries.find { it.name == prefs.getString("weather_shape", null) } ?: WeatherShape.SNOW,
            overCards = prefs.getBoolean("weather_front", false), count = prefs.getInt("weather_count", 55),
            speed = prefs.getFloat("weather_speed", 55f), wind = prefs.getFloat("weather_wind", 15f),
            size = prefs.getFloat("weather_size", 1f), startTab = prefs.getString("start_tab", "dashboard") ?: "dashboard"
        ).sanitized()
    }
}

private fun Float.bounded(min: Float, max: Float, fallback: Float) = if (isFinite()) coerceIn(min, max) else fallback

internal val LocalAppearance = compositionLocalOf { Appearance() }
internal val LocalChangeAppearance = staticCompositionLocalOf<((Appearance) -> Appearance) -> Unit> { {} }
