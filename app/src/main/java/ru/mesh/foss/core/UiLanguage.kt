package ru.mesh.foss.core

import ru.mesh.foss.R
import ru.mesh.foss.ui.LocalAppLanguageSetter

import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Android-обёртка над общим [Lang]: держит Compose-состояние для перерисовки
 * при смене языка и создаёт локализованный Context. Сам язык и тексты живут в
 * `:shared`, чтобы их мог использовать Linux-клиент.
 */
internal object UiLanguage {
    val names: Map<String, String> get() = Lang.names

    var code by mutableStateOf(Lang.code)
        private set

    val locale: Locale get() = Lang.locale

    fun select(value: String?) {
        Lang.select(value)
        code = Lang.code
    }

    fun context(base: Context): Context {
        val config = Configuration(base.resources.configuration).apply { setLocale(UiLanguage.locale) }
        return ContextThemeWrapper(base, R.style.Theme_MeshRanker).apply { applyOverrideConfiguration(config) }
    }
}

@Composable
internal fun LanguagePicker() {
    val select = LocalAppLanguageSetter.current
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) { Text(UiLanguage.names.getValue(UiLanguage.code) + " ▾") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            UiLanguage.names.forEach { (code, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = {
                    open = false
                    select(code)
                })
            }
        }
    }
}
