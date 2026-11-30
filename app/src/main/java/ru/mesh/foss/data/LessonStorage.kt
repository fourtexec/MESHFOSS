package ru.mesh.foss.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal fun schoolStorageUrl(link: String?): String? {
    val url = link?.toHttpUrlOrNull() ?: return null
    if (!url.isHttps || url.port != 443 || !url.host.endsWith(".mos.ru") ||
        url.username.isNotEmpty() || url.password.isNotEmpty()) return null
    return url.toString()
}
