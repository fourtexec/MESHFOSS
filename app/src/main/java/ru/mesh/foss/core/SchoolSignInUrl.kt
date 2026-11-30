package ru.mesh.foss.core

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal object SchoolSignInUrl {
    fun host(value: String): String? = httpsHost(value)?.takeIf { it == "login.mos.ru" || it == "school.mos.ru" }

    fun canOpenQr(value: String): Boolean {
        val host = httpsHost(value) ?: return false
        return host == "mos.ru" || host.endsWith(".mos.ru")
    }

    private fun httpsHost(value: String): String? {
        val url = value.toHttpUrlOrNull() ?: return null
        if (!url.isHttps || url.port != 443 || url.username.isNotEmpty() || url.password.isNotEmpty()) return null
        return url.host
    }
}
