package ru.mesh.foss.data

import ru.mesh.foss.core.MeshLog

import android.content.Context
import android.webkit.CookieManager
import org.json.JSONObject

private const val CDZ_BASE = "https://uchebnik.mos.ru"

/**
 * Android-адаптер для общего [CdzNativeClient]: собирает cookie jar из
 * SessionStore и WebView CookieManager. Сам клиент живёт в `:shared` и не
 * зависит от Android, поэтому на Linux используется другой адаптер.
 */
fun cdzNativeFromSession(context: Context, pageUrl: String): CdzNativeClient {
    val store = SessionStore(context, AccountRegistry(context).activeScope())
    val jar = CookieJson.parse(store.authCookies).toMutableMap()
    CookieManager.getInstance().getCookie(CDZ_BASE)
        ?.split(';')?.forEach { pair ->
            val key = pair.substringBefore('=').trim()
            val value = pair.substringAfter('=').trim()
            if (key.isNotBlank() && value.isNotBlank()) jar[key] = value
        }
    val token = jar["aupd_token"]?.takeIf { it.isNotBlank() } ?: store.token
    MeshLog.log(
        "CDZ",
        "session: cookies=${jar.size} есть токен=${!token.isNullOrBlank()}"
    )
    return CdzNativeClient(
        pageUrl = pageUrl,
        token = token,
        profileId = store.studentId,
        userId = jar["obr_id"],
        personId = store.personId,
        cookies = jar,
        onCookiesChanged = { fresh ->
            store.authCookies = JSONObject(fresh as Map<*, *>).toString()
            // SSO uchebnik может обновить aupd_token раньше MeshClient.
            fresh["aupd_token"]?.takeIf { it.isNotBlank() }?.let { store.token = it }
        },
    )
}
