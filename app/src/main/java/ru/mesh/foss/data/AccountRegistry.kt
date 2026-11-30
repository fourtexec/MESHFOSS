package ru.mesh.foss.data

import android.content.Context

/**
 * Активный scope сессии.
 *
 * Исторически здесь хранился список аккаунтов и пользовательское переключение.
 * Такого интерфейса больше нет, но активный id остаётся в общих настройках:
 * виджеты, нативный ЦДЗ и фоновое обновление должны читать те же файлы
 * `SessionStore`, что и UI. Старые ключи списка аккаунтов не используются.
 */
class AccountRegistry(context: Context) {

    companion object {
        private const val PREFS = "mesh_settings"
        private const val KEY_ACTIVE = "active_account_v1"

        /** Легаси-сессия: файлы `SessionStore` без префикса. */
        const val LEGACY = ""

        fun scopeFor(key: String): String =
            if (key == LEGACY) LEGACY else "a" + key.take(16).map { c ->
                if (c.isLetterOrDigit()) c else '_'
            }.joinToString("")
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun activeId(): String = prefs.getString(KEY_ACTIVE, null).orEmpty()

    fun activeScope(): String = scopeFor(activeId())

    /** Первый вход после обновления: легаси-данные остаются активными. */
    fun ensureLegacy() {
        if (!prefs.contains(KEY_ACTIVE)) {
            prefs.edit().putString(KEY_ACTIVE, LEGACY).apply()
        }
    }
}
