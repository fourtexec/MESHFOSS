package ru.mesh.foss.data

import ru.mesh.foss.core.MeshLog
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ru.mesh.foss.data.api.CdzReadApi

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/** Сессия выбранного аккаунта для просмотра материалов и сохранённых результатов. */
class CdzNativeClient(
    private val pageUrl: String,
    private val token: String?,
    private val profileId: String?,
    private val userId: String?,
    private val personId: String?,
    private val cookies: Map<String, String>,
    private val onCookiesChanged: ((Map<String, String>) -> Unit)? = null,
) {
    companion object {
        private const val BASE = "https://uchebnik.mos.ru"
        // uchebnik привязывает сессию к desktop UA: с Android UA refresh отдаёт 401.
        private const val UA = "Mozilla/5.0 (X11; Linux x86_64; rv:160.0) Gecko/20100101 Firefox/160.0"
        const val PROFILE_KEY = "cdz_native_profile_v1"

        /** uchebnik ждёт профиль school, а не student_id. */
        fun profileJson(profileId: String?, userId: String?): String =
            JSONObject().put("id", profileId.orEmpty()).put("type", "student").toString()

        /** Set-Cookie без зависимости от регистра ключа в headerFields. */
        private fun setCookies(connection: HttpURLConnection): List<String> {
            val fields = runCatching { connection.headerFields }.getOrNull() ?: return emptyList()
            return fields.entries
                .filter { it.key?.equals("Set-Cookie", ignoreCase = true) == true }
                .flatMap { it.value.orEmpty() }
        }

        /** claims из JWT; при ошибке — пустой объект, без логирования токена. */
        private fun claimsOf(token: String): JSONObject {
            if (token.isBlank()) return JSONObject()
            return runCatching {
                val part = token.substringAfter('.').substringBefore('.')
                val padded = part + "=".repeat((4 - part.length % 4) % 4)
                JSONObject(
                    String(java.util.Base64.getUrlDecoder().decode(padded), Charsets.UTF_8)
                )
            }.getOrDefault(JSONObject())
        }

        /** Результаты запрашиваются с cookie выбранного аккаунта. */
        fun fromSession(context: Context, pageUrl: String): CdzNativeClient {
            val store = SessionStore(context, AccountRegistry(context).activeScope())
            val jar = CookieJson.parse(store.authCookies).toMutableMap()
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
    }

    private var accessToken: String = token.orEmpty()
    private val jar = LinkedHashMap(cookies)
    private val gson = GsonBuilder().setLenient().create()
    private val reads by lazy {
        Retrofit.Builder().baseUrl("$BASE/").client(OkHttpClient.Builder().followRedirects(false).build())
            .addConverterFactory(GsonConverterFactory.create(gson)).build().create(CdzReadApi::class.java)
    }

    /** accessTokenEom (15 мин) и его claims — User-Id/Profile-Id для uchebnik. */
    private var tokenClaims: JSONObject = claimsOf(accessToken)
    private var eomUserId: String = tokenClaims.optString("usr").takeIf { it.isNotBlank() }
        ?: tokenClaims.optString("sub").orEmpty()
    private var eomProfileId: String = tokenClaims.optJSONArray("prf")
        ?.optJSONObject(0)?.optString("id").orEmpty()
    private var eomProfileJson: String = profileJson(eomProfileId, eomUserId)

    private fun persistCookies() {
        onCookiesChanged?.invoke(jar.toMap())
    }

    private fun applyAccessToken(value: String) {
        if (value.isBlank()) return
        accessToken = value
        tokenClaims = claimsOf(value)
        tokenClaims.optString("usr").takeIf { it.isNotBlank() }?.let { eomUserId = it }
            ?: tokenClaims.optString("sub").takeIf { it.isNotBlank() }?.let { eomUserId = it }
        val profiles = tokenClaims.optJSONArray("prf")
        val profile = profiles?.let { list ->
            (0 until list.length()).mapNotNull { list.optJSONObject(it) }
                .firstOrNull { it.optString("id") == eomProfileId }
                ?: list.optJSONObject(0)
        }
        if (profile != null) {
            eomProfileId = profile.optString("id")
            eomProfileJson = profile.toString()
        }
    }

    fun updateCookie(name: String, value: String) {
        if (name.isNotBlank() && value.isNotBlank()) jar[name] = value
    }
    fun persistCookiesNow() = persistCookies()
    fun currentToken(): String? = token
    fun currentAccessToken(): String? = accessToken.takeIf { it.isNotBlank() }
    fun currentProfileId(): String? = profileId
    fun currentUserId(): String? = userId
    fun currentPersonId(): String? = personId
    fun currentCookies(): Map<String, String> = jar.toMap()

    /**
     * Заголовки read-only `webtests`-запросов: EOM-токен, профиль, cookie.
     * Используется Retrofit-клиентом олимпиадных попыток; сам метод сети не делает.
     */
    fun webtestsHeaders(): Map<String, String> = baseHeaders("application/json")

    private fun cookieHeader(): String = jar.entries.joinToString("; ") { "${it.key}=${it.value}" }

    private fun baseHeaders(contentType: String): Map<String, String> = buildMap {
        put("User-Agent", UA)
        put("Accept", "application/json;charset=UTF-8")
        put("Content-Type", contentType)
        put("User-Id", eomUserId.ifBlank { userId.orEmpty() })
        put("Profile-Id", eomProfileId.ifBlank { profileId.orEmpty() })
        put("Profile", eomProfileJson.ifBlank { profileJson(profileId, userId) })
        if (accessToken.isNotBlank()) put("Authorization", "Bearer $accessToken")
        put("X-Mes-Subsystem", "testw")
        put("Origin", BASE)
        put("Referer", pageUrl)
        if (jar.isNotEmpty()) put("Cookie", cookieHeader())
    }

    /**
     * Обмен cookie-сессии на 15-минутный accessTokenEom. Это НЕ создание попытки —
     * только авторизация (docs §3.5 и §16.1). Повторяем перед работой, т.к. токен живёт 15 мин.
     */
    suspend fun refreshSession(): Boolean = withContext(Dispatchers.IO) {
        // QR-вход уже содержит Session-*; обычный refresh дешевле SSO.
        // JSON-вход (`mos_cookies.json`) даёт только school-куки, поэтому
        // сразу поднимаем библиотечную сессию, не тратя запрос на 401.
        if (CdzSessionBootstrap.hasSessionCookies(jar) && refreshOnce()) {
            return@withContext true
        }

        MeshLog.log("CDZ", "refresh: поднимаю SSO-сессию uchebnik")
        val boot = CdzSessionBootstrap.bootstrap(jar)
        if (boot == null) {
            MeshLog.log("CDZ", "sso: не удалось")
            return@withContext false
        }
        jar.putAll(boot.cookies)
        boot.token?.takeIf { it.isNotBlank() }?.let { applyAccessToken(it) }
        persistCookies()
        val refreshed = refreshOnce()
        MeshLog.log(
            "CDZ",
            "sso: refresh=$refreshed token=${accessToken.isNotBlank()} " +
                "session=${CdzSessionBootstrap.hasSessionCookies(jar)}"
        )
        refreshed || accessToken.isNotBlank()
    }

    /** Один refresh по уже существующей `Session-*`; не делает SSO. */
    private fun refreshOnce(): Boolean {
        val headers = buildMap {
            put("User-Agent", UA)
            put("Accept", "application/json;charset=UTF-8")
            put("Content-Type", "application/json")
            // docs §16.1: первый refresh уходит без Bearer и пользовательских ID —
            // сервер выдаёт accessTokenEom и profileId по cookie-сессии.
            put("X-Mes-Subsystem", "testw")
            put("Origin", BASE)
            put("Referer", pageUrl)
            if (jar.isNotEmpty()) put("Cookie", cookieHeader())
        }
        val connection = URL("$BASE/acl/api/session/v2/refresh").openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.connectTimeout = 20_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = false
        headers.forEach { (key, value) -> if (value.isNotBlank()) connection.setRequestProperty(key, value) }
        connection.doOutput = true
        connection.setFixedLengthStreamingMode(4)
        connection.outputStream.use { it.write("null".toByteArray(Charsets.UTF_8)) }
        val status: Int
        val text: String
        val cookies: List<String>
        try {
            status = connection.responseCode
            cookies = setCookies(connection)
            val stream = runCatching { connection.inputStream }.getOrNull() ?: connection.errorStream
            text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
        } finally {
            connection.disconnect()
        }
        MeshLog.log("CDZ", "refresh: HTTP $status setCookie=${cookies.size}")
        if (status !in 200..299) {
            return false
        }
        cookies.forEach { raw ->
            val pair = raw.substringBefore(';')
            val name = pair.substringBefore('=').trim()
            val value = pair.substringAfter('=').trim()
            if (name.isNotBlank() && value.isNotBlank()) jar[name] = value
        }
        val json = runCatching { JSONObject(text) }.getOrDefault(JSONObject())
        json.optString("accessTokenEom").takeIf { it.isNotBlank() }?.let { applyAccessToken(it) }
        json.optString("profileId").takeIf { it.isNotBlank() }?.let { id ->
            eomProfileId = id
            val prf = tokenClaims.optJSONArray("prf")
            var found = JSONObject().put("id", id).put("type", "student")
            if (prf != null) for (i in 0 until prf.length()) {
                val p = prf.optJSONObject(i) ?: continue
                if (p.optString("id") == id) { found = p; break }
            }
            eomProfileJson = found.toString()
        }
        persistCookies()
        MeshLog.log(
            "CDZ",
            "refresh ok: user=${eomUserId.isNotBlank()} profile=${eomProfileId.isNotBlank()} " +
                "token=${accessToken.isNotBlank()}"
        )
        return accessToken.isNotBlank()
    }

    /**
     * Метаданные видео-материала: `custom_meta.file_url` и субтитры.
     *
     * Это только чтение. Если accessTokenEom ещё нет или он истёк, сначала
     * обновляем сессию; повторяем запрос один раз после 401.
     */
    suspend fun loadMaterial(materialId: String): JSONObject? {
        if (materialId.isBlank()) return null
        if (accessToken.isBlank()) refreshSession()
        var response = reads.media(materialId, webtestsHeaders())
        if (response.code() == 401) {
            response.errorBody()?.close()
            if (refreshSession()) response = reads.media(materialId, webtestsHeaders())
        }
        response.errorBody()?.close()
        return response.body()?.let { JSONObject(gson.toJson(it)) }
    }

    suspend fun attemptResult(challenge: String, attemptId: Long): JSONObject {
        require(challenge.toLongOrNull()?.let { it > 0 } == true && attemptId > 0)
        return JSONObject(gson.toJson(reads.result(challenge, attemptId, webtestsHeaders())))
    }
}
