package ru.mesh.foss.core

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal object SchoolSignInUrl {
    fun host(value: String): String? {
        val url = value.toHttpUrlOrNull() ?: return null
        if (!url.isHttps || url.port != 443 || url.username.isNotEmpty() || url.password.isNotEmpty()) return null
        return url.host.takeIf { it == "login.mos.ru" || it == "school.mos.ru" }
    }
}
