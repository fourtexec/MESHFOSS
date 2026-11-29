package ru.mesh.foss.core

import java.util.Locale

/**
 * Язык интерфейса, не зависящий от Android.
 *
 * Android-обёртка [ru.mesh.foss.core.UiLanguage] держит Compose-состояние и
 * синхронизирует его с этим объектом; Linux-клиент использует [Lang] напрямую.
 * [Words] и даты в [MeshCore] читают язык отсюда, поэтому общий модуль `:shared`
 * остаётся чистым JVM-кодом.
 */
object Lang {
    val names: Map<String, String> = linkedMapOf(
        "ru" to "Русский",
        "en" to "English",
        "hu" to "Magyar",
        "es" to "Español",
        "fr" to "Français",
    )

    @Volatile
    var code: String = "ru"
        private set

    val locale: Locale
        get() = Locale.forLanguageTag(code)

    fun select(value: String?) {
        code = value?.takeIf { it in names } ?: "ru"
    }
}
