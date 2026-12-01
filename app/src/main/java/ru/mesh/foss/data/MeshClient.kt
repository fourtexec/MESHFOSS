package ru.mesh.foss.data

import ru.mesh.foss.core.*

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ru.mesh.foss.data.api.MeshApiService
import ru.mesh.foss.data.api.OlympiadApiService
import ru.mesh.foss.data.api.PortfolioApiService
import ru.mesh.foss.data.model.*
import ru.mesh.foss.data.model.MedicalRecord
import ru.mesh.foss.data.model.EgeOgeLevelDTO
import ru.mesh.foss.data.model.MealClientId
import ru.mesh.foss.data.model.MealOrder
import ru.mesh.foss.data.model.BuffetDish
import ru.mesh.foss.data.model.ClubQuery
import ru.mesh.foss.data.model.SoftSkillsSaveSurveyRequestDTO
import ru.mesh.foss.data.model.GiftQuery
import okhttp3.MultipartBody
import ru.mesh.foss.data.model.AttendanceResponse
import ru.mesh.foss.data.model.MarkDetail
import ru.mesh.foss.data.model.OlympiadDetail
import ru.mesh.foss.data.model.OlympiadDictionaries
import ru.mesh.foss.data.model.OlympiadDictionaryItem
import ru.mesh.foss.data.model.OlympiadOverviewRequest
import ru.mesh.foss.data.model.OlympiadOverviewResponse
import ru.mesh.foss.data.model.OlympiadPageRequest
import ru.mesh.foss.data.model.OlympiadParticipant
import ru.mesh.foss.data.model.OlympiadRecommendation
import ru.mesh.foss.data.model.OlympiadResult
import ru.mesh.foss.data.model.PortfolioAverageMark
import ru.mesh.foss.data.model.PortfolioContext
import ru.mesh.foss.data.model.PortfolioCulturalVisit
import ru.mesh.foss.data.model.PortfolioDiagnosticYear
import ru.mesh.foss.data.model.PortfolioEmployment
import ru.mesh.foss.data.model.PortfolioEvent
import ru.mesh.foss.data.model.PortfolioFinalYear
import ru.mesh.foss.data.model.PortfolioReward
import ru.mesh.foss.data.model.PortfolioWidget
import ru.mesh.foss.data.model.VisitDurationsResponse

/**
 * HTTP-клиент МЭШ на Retrofit + Gson.
 *
 * Авторизация передаётся явной картой заголовков, а не глобальным mutable
 * interceptor: это важно, потому что у питания и обновления токена разные
 * правила. При ответе 401 клиент один раз обновляет токен и повторяет запрос.
 *
 * Файл не зависит от Android-классов — покрыт обычными JVM-тестами.
 */
class MeshClient(
    var baseUrl: String = MeshCore.HOST,
    var token: String? = null,
    var profileId: String? = null,
    private val timeoutMs: Int = 20_000,
    var autoRefresh: Boolean = true,
    private val onToken: ((String) -> Unit)? = null,
    val nameCache: MutableMap<String, String> = mutableMapOf(),
    private val onName: ((String, String) -> Unit)? = null,
    /**
     * Текущий `aupd_token` из cookie jar аккаунта. ЦДЗ-сессия uchebnik может
     * обновить его раньше, чем MeshClient: такой токен нельзя терять, иначе
     * familyweb продолжает работать, а LRS отвечает 401.
     */
    private val cookieToken: (() -> String?)? = null,
    /** Полное обновление по cookie (OAuth), возвращает новый `aupd_token` или null. */
    private val refreshWithCookies: (() -> String?)? = null,
    /**
     * Cookie jar аккаунта для запросов, которым нужна именно браузерная сессия.
     * Сейчас это одноразовая ссылка запуска ЦДЗ: веб шлёт туда cookie вместе
     * с Bearer-токеном, и одного Authorization может быть недостаточно.
     */
    private val cookieJar: (() -> Map<String, String>)? = null,
    /** Автономный предпросмотр интерфейса с демо-данными без сети и токена МЭШ. */
    val previewMode: Boolean = false,
    val offlineDiary: OfflineDiary? = null,
) {

    /** Счётчик запросов — используется в диагностике. */
    var requestCount: Int = 0
        private set

    /**
     * После неудачного продления не дёргаем /v2/token/refresh на каждый
     * параллельный запрос: иначе один протухший токен превращается в шторм 403.
     */
    @Volatile
    private var refreshBlockedUntil: Long = 0L
    private val refreshFailureCooldownMs = 30_000L

    /** Не запускаем повторный OAuth по cookie для каждого параллельного 401. */
    @Volatile
    private var lastRefreshAt: Long = 0L
    private val refreshSuccessCooldownMs = 10_000L

    private companion object {
        /** С запасом ниже типичного лимита заголовков 8 КБ. */
        const val MAX_COOKIE_HEADER_LENGTH = 6_000

        /** Веб-портфолио запрашивает списки с `size=9999`. */
        const val PORTFOLIO_LIST_SIZE = 9999

        /**
         * Портфолио — отдельная подсистема МЭШ. Если отправить роль
         * семейного API (`2:2`) или не отправить её вовсе, контекст отвечает
         * `500 code 442: Отсутствуют обязательные параметры: aupd_current_role`.
         */
        const val PORTFOLIO_SUBSYSTEM_ID = "4"
        const val PORTFOLIO_CURRENT_ROLE = "4:1"
    }

    private val gson = GsonBuilder().setLenient().create()

    private val http = OkHttpClient.Builder()
        .connectTimeout(timeoutMs.toLong(), TimeUnit.MILLISECONDS)
        .readTimeout(timeoutMs.toLong(), TimeUnit.MILLISECONDS)
        .writeTimeout(timeoutMs.toLong(), TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .apply {
            if (previewMode) addInterceptor(PreviewMockInterceptor())
            else offlineDiary?.let { addInterceptor(it) }
        }
        .build()

    @Volatile
    private var cachedBase: String? = null

    @Volatile
    private var cachedService: MeshApiService? = null

    @Volatile
    private var cachedOlympiadBase: String? = null

    @Volatile
    private var cachedOlympiadService: OlympiadApiService? = null

    @Volatile
    private var cachedPortfolioBase: String? = null

    @Volatile
    private var cachedPortfolioService: PortfolioApiService? = null

    // A lost response must never replay a purchase, including a 503 with Retry-After: 0.
    private val giftWriteHttp by lazy {
        http.newBuilder().retryOnConnectionFailure(false).followRedirects(false).followSslRedirects(false)
            .addInterceptor { chain ->
                val request = chain.request()
                val body = requireNotNull(request.body)
                val once = object : okhttp3.RequestBody() {
                    override fun contentType() = body.contentType()
                    override fun contentLength() = body.contentLength()
                    override fun writeTo(sink: okio.BufferedSink) = body.writeTo(sink)
                    override fun isOneShot() = true
                }
                chain.proceed(request.newBuilder().method(request.method, once).build())
            }.build()
    }

    private fun createService(client: OkHttpClient): MeshApiService =
        Retrofit.Builder()
            .baseUrl(baseUrl.trimEnd('/') + "/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(MeshApiService::class.java)

    @Synchronized
    private fun api(): MeshApiService {
        val normalized = baseUrl.trimEnd('/') + "/"
        cachedService?.takeIf { cachedBase == normalized }?.let { return it }
        val built = createService(http)
        cachedBase = normalized
        cachedService = built
        return built
    }

    /** Отдельный контракт публичного раздела «Олимпиады». */
    @Synchronized
    private fun olympiadApi(): OlympiadApiService {
        val normalized = baseUrl.trimEnd('/') + "/api/contests/exec/v1/"
        cachedOlympiadService?.takeIf { cachedOlympiadBase == normalized }?.let { return it }
        val built = Retrofit.Builder()
            .baseUrl(normalized)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(OlympiadApiService::class.java)
        cachedOlympiadBase = normalized
        cachedOlympiadService = built
        return built
    }

    /** Отдельный read-only контракт веб-портфолио. */
    @Synchronized
    private fun portfolioApi(): PortfolioApiService {
        val normalized = baseUrl.trimEnd('/') + "/portfolio/app/"
        cachedPortfolioService?.takeIf { cachedPortfolioBase == normalized }?.let { return it }
        val built = Retrofit.Builder()
            .baseUrl(normalized)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(PortfolioApiService::class.java)
        cachedPortfolioBase = normalized
        cachedPortfolioService = built
        return built
    }

    private fun headers(
        extra: Map<String, String> = emptyMap(),
        includeAuthToken: Boolean = true
    ): Map<String, String> =
        MeshCore.baseHeaders() + MeshCore.authHeaders(token, profileId, includeAuthToken) + extra

    /**
     * Заголовки публичного раздела олимпиад.
     *
     * Веб-приложение `/contests` шлёт `x-mes-subsystem: constuweb` и не
     * передаёт `Profile-Id`, `Profile-Type` или `Auth-Token` семейного API.
     */
    private fun olympiadHeaders(): Map<String, String> =
        (headers(includeAuthToken = false) + mapOf(
            "Accept" to "application/json",
            "X-Mes-Subsystem" to "constuweb"
        )) - "Profile-Id" - "Profile-Type" - "X-Mes-RoleId"

    /**
     * Заголовки веб-портфолио.
     *
     * HAR `school.mos.ru/portfolio/student/study` подтверждает Bearer-токен и
     * `x-mes-subsystem: studentportfolioweb`; семейные заголовки не нужны.
     */
    private fun portfolioHeaders(): Map<String, String> {
        val extra = mutableMapOf(
            "Accept" to "application/json",
            "X-Mes-Subsystem" to "studentportfolioweb",
            "Referer" to (baseUrl.trimEnd('/') + "/portfolio/student/study")
        )
        portfolioCookieHeader()?.let { extra["Cookie"] = it }
        return (headers(includeAuthToken = false) + extra) -
            "Profile-Id" - "Profile-Type" - "X-Mes-RoleId"
    }

    /**
     * Cookie для `/portfolio/app/`.
     *
     * HAR портфолио показывает `subsystem_id=4` и `aupd_current_role=4:1`
     * (не семейные `2:2`). Без cookie контекст отвечает 500, даже если
     * Bearer-токен валиден. Отправляем только известные auth/session-куки
     * и ограничиваем длину, чтобы не получить 431.
     */
    private fun portfolioCookieHeader(): String? {
        val jar = runCatching { cookieJar?.invoke() }.getOrNull().orEmpty()
        val authToken = jar["aupd_token"]?.takeIf { it.isNotBlank() }
            ?: token?.takeIf { it.isNotBlank() }
        val ordered = listOf(
            "aupd_token" to authToken,
            "auth_flag" to (jar["auth_flag"] ?: "main"),
            "subsystem_id" to PORTFOLIO_SUBSYSTEM_ID,
            "aupd_current_role" to PORTFOLIO_CURRENT_ROLE,
            "Ltpatoken2" to jar["Ltpatoken2"],
            "JSESSIONID" to jar["JSESSIONID"],
            "obr_id" to jar["obr_id"],
            "user_login" to jar["user_login"],
            "cluster" to jar["cluster"],
            "student_person_id" to jar["student_person_id"]
        )
        val header = StringBuilder()
        ordered.forEach { (name, raw) ->
            val value = raw?.trim().orEmpty()
            if (value.isBlank()) return@forEach
            if (value.any { it == '\r' || it == '\n' || it == ';' }) return@forEach
            val pair = "$name=$value"
            if (header.length > 0 && header.length + 2 + pair.length > MAX_COOKIE_HEADER_LENGTH) {
                return@forEach
            }
            if (header.length > 0) header.append("; ")
            header.append(pair)
        }
        return header.toString().ifBlank { null }
    }

    private fun refreshHeaders(current: String): Map<String, String> =
        MeshCore.baseHeaders() + MeshCore.authHeaders(current, null)

    private fun networkError(error: Exception): MeshCore.MeshError = when (error) {
        is SocketTimeoutException -> MeshCore.MeshError(Words.MeshRequestTimedOut.text, "timeout", 0, error)
        is UnknownHostException -> MeshCore.MeshError(Words.CannotReachSchoolMosRu.text, "network", 0, error)
        else -> MeshCore.MeshError(Words.NetworkError(error.message), "network", 0, error)
    }

    private fun httpError(code: Int, path: String): MeshCore.MeshError = when (code) {
        401 -> MeshCore.MeshError(Words.Unauthorised.text, "unauthorized", 401)
        403 -> MeshCore.MeshError(Words.AccessDenied.text, "forbidden", 403)
        404 -> MeshCore.MeshError(Words.MethodNotFound(path), "not-found", 404)
        else -> MeshCore.MeshError(Words.MeshErrorHttp(code), "http-$code", code)
    }

    /**
     * GET, у которого отсутствие подресурса — нормальный ответ.
     *
     * `404` для `/participant` означает «не участвовал», а `204` приходит
     * у `/recommendation` без тела. Оба случая не должны ломать карточку.
     */
    private fun <T> optional(callFactory: () -> Call<T>, path: String): T? =
        try {
            execute(callFactory, path)
        } catch (error: MeshCore.MeshError) {
            if (error.status == 404 || error.status == 204) null else throw error
        }

    /**
     * Единая точка выполнения запроса: коды, сеть и однократное обновление токена.
     * [callFactory] вызывается на каждую попытку: после refresh заголовки должны
     * пересобраться с новым токеном, иначе повтор снова получит 401.
     */
    private fun <T> execute(
        callFactory: () -> Call<T>,
        path: String,
        retryOn401: Boolean = true,
        emptyBody: (() -> T)? = null,
    ): T {
        var attempt = 0
        val maxAttempts = when {
            !autoRefresh || !retryOn401 -> 1
            // cookie-токен может быть свежее текущего, а полный OAuth по cookie —
            // запасной путь, если и он не подошёл.
            cookieToken != null || refreshWithCookies != null -> 3
            else -> 2
        }
        while (attempt < maxAttempts) {
            attempt++
            requestCount++
            // Токен, с которым ушёл именно этот запрос. Если параллельный
            // запрос уже обновил токен, повтор не должен запускать второй
            // refresh: иначе короткоживущие токены будут гоняться друг за другом.
            val usedToken = token
            val call = callFactory()
            if (MeshLog.enabled) MeshLog.log("HTTP", Sensitive.scrub("→ " + call.request().method))
            val response = try {
                call.execute()
            } catch (error: SocketTimeoutException) {
                MeshLog.error("HTTP", error)
                throw networkError(error)
            } catch (error: UnknownHostException) {
                MeshLog.error("HTTP", error)
                throw networkError(error)
            } catch (error: IOException) {
                MeshLog.error("HTTP", error)
                throw networkError(error)
            } catch (error: Exception) {
                MeshLog.error("HTTP", error)
                throw networkError(error)
            }
            if (response.isSuccessful) {
                if (MeshLog.enabled) {
                    MeshLog.log("HTTP", Sensitive.scrub("← ${response.code()} ${call.request().method}"))
                }
                return response.body() ?: emptyBody?.invoke()
                    ?: throw MeshCore.MeshError(Words.InvalidResponseFromMesh.text, "invalid-json", response.code())
            }
            val code = response.code()
            response.errorBody()?.close()
            if (MeshLog.enabled) MeshLog.log("HTTP", Sensitive.scrub("← $code ${call.request().method}"))
            if (code == 401 && attempt < maxAttempts) {
                MeshLog.log("AUTH", "401 — обновляю токен")
                // Параллельный запрос мог уже обновить токен: тогда не крутим
                // refresh ещё раз, а сразу повторяем с актуальным.
                val alreadyRefreshed = token != usedToken
                if (alreadyRefreshed || refreshToken(force = true) != null) {
                    continue
                }
                throw MeshCore.MeshError(Words.TokenExpiredAndCouldNotBeRenewed.text, "unauthorized", 401)
            }
            throw httpError(code, path)
        }
        throw MeshCore.MeshError(Words.RequestFailed(path), "exhausted")
    }

    private fun toObject(element: JsonElement?): JSONObject? {
        if (element == null || element.isJsonNull) return null
        val text = element.toString()
        return try {
            JSONObject(text)
        } catch (error: Exception) {
            // Некоторые методы отдают массив на верхнем уровне.
            try {
                JSONObject().put("payload", JSONArray(text))
            } catch (inner: Exception) {
                MeshCore.extractTokenFromText(text)?.let { return JSONObject().put("token", it) }
                throw MeshCore.MeshError(Words.InvalidResponseFromMesh.text, "invalid-json", 0, error)
            }
        }
    }

    private fun <T> asObject(callFactory: () -> Call<T>, path: String): JSONObject? =
        toObject(execute(callFactory, path) as? JsonElement)

    /**
     * Обновление токена. Возвращает новый токен или null, если МЭШ его не выдал.
     *
     * Сначала берём `aupd_token` из cookie jar: ЦДЗ-сессия uchebnik обновляет его
     * через SSO, и он может быть свежее того, что остался в MeshClient. Если
     * cookie-токена нет или он не подошёл, проходим полный OAuth по cookie
     * (как refresh.sh), и только затем пробуем /v2/token/refresh.
     */
    @Synchronized
    fun refreshToken(force: Boolean = false): String? {
        if (previewMode) return token
        val current = token?.takeIf { it.isNotBlank() } ?: return null

        // Самый быстрый путь: cookie jar уже содержит более новый aupd_token.
        val fromCookies = runCatching { cookieToken?.invoke() }.getOrNull()
            ?.takeIf { it.isNotBlank() }
        val currentExpiry = tokenExpiry(current)
        val cookieExpiry = tokenExpiry(fromCookies)
        val cookieNotOlder = cookieExpiry == null || currentExpiry == null || cookieExpiry >= currentExpiry
        if (fromCookies != null && fromCookies != current && cookieNotOlder) {
            MeshLog.log("AUTH", "refresh: взят aupd_token из cookie")
            applyToken(fromCookies)
            return fromCookies
        }

        val now = System.currentTimeMillis()
        if (!force && now < refreshBlockedUntil) {
            MeshLog.log("AUTH", "refresh: пропуск после недавней ошибки")
            return null
        }
        if (!force && now - lastRefreshAt < refreshSuccessCooldownMs) {
            MeshLog.log("AUTH", "refresh: недавно обновлён")
            return token
        }

        // Полный OAuth по сохранённым кукам — единственный путь, который
        // гарантированно выдаёт новый aupd_token, понятный LRS.
        val viaCookies = try {
            refreshWithCookies?.invoke()
        } catch (error: Exception) {
            MeshLog.error("AUTH", error)
            null
        }
        if (!viaCookies.isNullOrBlank() && viaCookies != current) {
            MeshLog.log("AUTH", "refresh: cookie ok")
            applyToken(viaCookies)
            return viaCookies
        }

        // Запасной путь для аккаунтов без кук: обычный /v2/token/refresh.
        val fresh = try {
            requestCount++
            MeshLog.log("AUTH", "→ refresh token")
            val response = api()
                .refreshToken(MeshCore.ROLE_ID, MeshCore.SUBSYSTEM_ID, refreshHeaders(current))
                .execute()
            if (!response.isSuccessful) {
                MeshLog.log("AUTH", "refresh: HTTP ${response.code()}")
                null
            } else {
                val body = response.body()?.string().orEmpty()
                MeshCore.extractTokenFromText(body)
                    ?: MeshCore.extractTokenFromUrl(body)
                    ?: looseToken(body)
            }
        } catch (error: Exception) {
            MeshLog.error("AUTH", error)
            null
        }
        if (!fresh.isNullOrBlank() && fresh != current) {
            MeshLog.log("AUTH", "refresh: ok")
            applyToken(fresh)
            return fresh
        }
        MeshLog.log("AUTH", "refresh: токен не получен")
        refreshBlockedUntil = System.currentTimeMillis() + refreshFailureCooldownMs
        return null
    }

    private fun applyToken(fresh: String) {
        refreshBlockedUntil = 0L
        lastRefreshAt = System.currentTimeMillis()
        token = fresh
        onToken?.invoke(fresh)
    }

    /** `exp` из JWT; для непрозрачных токенов и демо — null. */
    private fun tokenExpiry(value: String?): Long? =
        MeshCore.decodeJwt(value)?.optLong("exp", 0L)?.takeIf { it > 0L }

    /**
     * «Мягкое» извлечение токена для демо-режима: локальный сервер отдаёт
     * короткие токены вида mock-token-2, не проходящие строгую проверку.
     */
    private fun looseToken(body: String): String? {
        val loose = Regex("^https?://(127\\.0\\.0\\.1|localhost|\\[::1\\])(:\\d+)?", RegexOption.IGNORE_CASE)
            .containsMatchIn(baseUrl)
        if (!loose || body.isBlank()) return null
        return runCatching { JSONObject(body).optString("token").takeIf { it.isNotBlank() } }.getOrNull()
    }

    fun fetchProfile(): JSONObject {
        val json = asObject({ api().profile(headers()) }, MeshCore.Paths.PROFILE)
            ?: throw MeshCore.MeshError(Words.EmptyProfileResponse.text, "invalid-json")
        return MeshCore.normalizeProfile(json)
    }

    /**
     * Вход по токену: проверяем токен профилем и запоминаем ученика.
     * @return JSONObject { token, profile, child, profileId }
     */
    fun signIn(rawToken: String?): JSONObject {
        val candidate = MeshCore.extractToken(rawToken) ?: rawToken?.trim() ?: ""
        if (candidate.isEmpty()) throw MeshCore.MeshError(Words.EmptyToken.text, "bad-token")
        // Демо-режим работает с локальным сервером, где токены короткие.
        val loose = Regex("^https?://(127\\.0\\.0\\.1|localhost|\\[::1\\])(:\\d+)?", RegexOption.IGNORE_CASE)
            .containsMatchIn(baseUrl)
        if (!MeshCore.looksLikeToken(candidate) && !loose) {
            throw MeshCore.MeshError(Words.InvalidMeshToken.text, "bad-token")
        }
        token = candidate
        val profile = fetchProfile()
        val child = profile.optJSONObject("defaultChild")
        profileId = child?.optString("id")?.takeIf { it.isNotBlank() }
        return JSONObject()
            .put("token", candidate)
            .put("profile", profile)
            .put("child", child ?: JSONObject.NULL)
            .put("profileId", profileId ?: JSONObject.NULL)
    }

    fun getSubjects(personId: String?, date: String = MeshCore.today()): JSONArray {
        val json = asObject({ api().subjects(date, personId, headers()) }, MeshCore.Paths.SUBJECTS)
        val list = MeshCore.payloadList(json)
        val result = JSONArray()
        for (i in 0 until list.length()) {
            list.optJSONObject(i)?.let { result.put(MeshCore.normalizeSubject(it)) }
        }
        return result
    }

    fun getRank(personId: String?, date: String = MeshCore.today(), subjectId: String? = null): JSONArray {
        val json = asObject({ api().rank(personId, date, subjectId, headers()) }, MeshCore.Paths.RANK)
        return MeshCore.payloadList(json)
    }

    private fun rawMarks(studentId: String?, from: String, to: String): JSONArray =
        MeshCore.payloadList(asObject({ api().marks(studentId, from, to, headers()) }, MeshCore.Paths.MARKS))

    fun getMarks(studentId: String?, from: String, to: String): List<JSONObject> {
        val list = rawMarks(studentId, from, to)
        return (0 until list.length())
            .mapNotNull { list.optJSONObject(it)?.let { mark -> MeshCore.normalizeMark(mark) } }
            .sortedByDescending { it.optString("date") }
    }

    private fun mobileHeaders(subsystem: String = "familymp", legacyToken: Boolean = false) =
        headers(mapOf("X-Mes-Subsystem" to subsystem, "Client-Type" to "diary-mobile"), legacyToken) - "Content-Type"

    fun getEvents(studentId: String) = execute({ api().eventFeed(studentId, mobileHeaders()) }, "notifications/search").items

    fun getSchoolTerms(studentId: String) =
        execute({ api().schoolPeriods(studentId, mobileHeaders(legacyToken = true)) }, "periods_schedules")
            .flatMap { it.periods.orEmpty() }
    fun getVacations(studentId: String) = getSchoolTerms(studentId).filter { it.vacation == true }.distinct().sortedBy { it.begin }

    fun getMedicalRecords(studentId: String, personId: String, from: String, to: String = from): List<MedicalRecord> {
        val all = linkedSetOf<ru.mesh.foss.data.model.MedicalRecord>()
        var page = 1
        do {
            val records = execute({ api().medicalRecords(studentId, personId, from, to, page, 100,
                mobileHeaders(legacyToken = true)) }, "emias_medical_recommendations")
            val added = all.addAll(records)
            page++
        } while (records.size == 100 && added)
        return all.filter { (it.studentId == null || it.studentId == studentId) && it.date.orEmpty().take(10) in from..to }
    }

    fun getWeekSchedule(person: String, from: String, to: String): List<CalendarSlot> =
        execute({ api().calendarWeek(person, from, to, "PLAN,AE,EC,PROF",
            mobileHeaders() + ("X-Mes-Role" to "STUDENT")) }, "eventcalendar/events").events.orEmpty()

    fun getWeekScheduleDays(person: String, from: String, to: String, hideExtra: Boolean): Set<String> =
        schoolDays(getWeekSchedule(person, from, to), hideExtra)

    private fun mobilePortfolioHeaders() = mobileHeaders() + ("Cookie" to "aupd_current_role=4:2")

    fun getDiagnosticRank(person: String) =
        execute({ api().diagnosticRank(person, mobilePortfolioHeaders()) }, "diagnostic/independent-rating").data.orEmpty()

    fun getPortfolioDetails(entity: String, id: Long) =
        execute({ api().portfolioDetails(entity, id, mobilePortfolioHeaders()) }, "portfolio/items").data

    fun getPortfolioAttachment(person: String, id: Long) =
        execute({ api().portfolioAttachment(id, person, mobilePortfolioHeaders()) }, "portfolio/attachment")

    fun getAvatars(person: String) =
        execute({ api().profileAvatars(person, mobileHeaders(legacyToken = true)) }, "avatars")

    fun setAvatar(person: String, avatar: Long) =
        execute({ api().chooseAvatar(person, avatar, true, mobileHeaders(legacyToken = true)) }, "avatars", emptyBody = {})

    fun removeAvatar(person: String, avatar: Long) =
        execute({ api().deleteAvatar(person, avatar, mobileHeaders(legacyToken = true)) }, "avatars", emptyBody = {})

    fun uploadAvatar(person: String, jpeg: ByteArray): ru.mesh.foss.data.model.ProfileAvatar {
        val file = MultipartBody.Part.createFormData("file", "avatar.jpg", jpeg.toRequestBody("image/jpeg".toMediaType()))
        return execute({ api().uploadAvatar(person, file, "true".toRequestBody("text/plain".toMediaType()),
            mobileHeaders(legacyToken = true)) }, "avatars", retryOn401 = false)
    }

    private val giftMediaApi by lazy {
        createService(http.newBuilder().followRedirects(false).followSslRedirects(false).build())
    }

    fun getAvatarImage(raw: String) = getSchoolImage(raw, api())

    // Reward artwork is public. Do not follow redirects or attach session headers.
    fun getSchoolImage(raw: String) = getSchoolImage(raw, giftMediaApi)

    private fun getSchoolImage(raw: String, service: MeshApiService): ResponseBody {
        val url = raw.toHttpUrlOrNull()
        require(url != null && url.isHttps && url.username.isEmpty() && url.password.isEmpty() &&
            (url.host == "mos.ru" || url.host.endsWith(".mos.ru")))
        return execute({ service.avatarImage(url.toString()) }, "school/image", retryOn401 = false)
    }

    fun getStudentCardQr(student: String) =
        execute({ api().studentCardQr(student, mobileHeaders("familypom")) }, "student-card/qr")

    fun getGradebook(student: String, forms: List<String>, year: Int?) =
        execute({ api().attestation(student, forms, year, true.takeIf { year == null }, mobileHeaders("familypom")) }, "attestation")

    fun getGradebookPdf(student: String, person: String, school: Long) =
        execute({ api().attestationFile(student, person, school, mobileHeaders("familypom")) }, "attestation/file")

    fun getExamCatalog(): List<EgeOgeLevelDTO> {
        val catalog = try {
            execute({ api().examCatalog(mobileHeaders().filterKeys { it == "Authorization" || it == "X-Mes-Subsystem" }) }, "egeoge")
        } catch (error: MeshCore.MeshError) {
            execute({ api().schoolExamCatalog(mobileHeaders()) }, "egeoge")
        }
        return catalog.levels
    }

    fun getExamSubject(exam: Long) =
        execute({ api().examSubject(exam) }, "egeoge/subject")

    fun getExamMaterials(exam: Long, task: Long) =
        execute({ api().examMaterials(exam, task) }, "egeoge/materials")

    fun getExamPreview(type: String, id: Long) =
        execute({ api().materialPreview(type, id, mobileHeaders() + ("X-Mes-GlobalRoleId" to "1")) }, "stateexam/preview")

    fun getMealHistory(person: String, from: String, to: String): List<MealOrder> {
        val clientId = clientIdParam(person)
        fun read(start: String, end: String, limit: Int): List<MealOrder> {
            val page = execute({ api().mealHistory(clientId, start, end, limit,
                headers(foodHeaders(), includeAuthToken = false)) }, "meals/orders")
            if (page.hasNext != true) return page.orders.orEmpty()
            if (start == end) {
                if (limit >= 1600) throw MeshCore.MeshError(Words.InvalidResponseFromMesh.text)
                return read(start, end, limit * 2)
            }
            // The API documents a limit, but no offset. Split an overflowing date range.
            val dates = generateSequence(start) { if (it < end) MeshCore.addDays(it, 1) else null }.toList()
            val split = dates.size / 2
            return read(start, dates[split - 1], limit) + read(dates[split], end, limit)
        }
        require(from <= to)
        return read(from, to, 100).sortedByDescending { it.deliveredAt ?: it.createdAt }
    }

    fun getBuffet(person: String, date: String): List<BuffetDish> {
        val menu = optional({ api().buffet(clientIdParam(person), date, date, "in",
            headers(foodHeaders(), includeAuthToken = false)) }, "menu/buffet")
        return menu?.dishes ?: execute({ api().buffetLegacy(date, person,
            headers(foodHeaders(), includeAuthToken = false)) }, "menu/buffet").dishes
    }

    fun getExams(personId: String) = execute({ api().examResults(personId, mobilePortfolioHeaders()) }, "govexams/list").exams.orEmpty()

    fun findClubs(query: String, openOnly: Boolean? = true.takeIf { query.isBlank() }, page: Int = 1) = execute({
        require(page in 1..(Int.MAX_VALUE / 25))
        val id = query.trim().removePrefix("#").removePrefix("id:").trim().toLongOrNull()
        val auth = mobileHeaders(legacyToken = true)
        if (id != null) api().clubById(id, auth)
        else api().clubs(ClubQuery(query.trim().ifEmpty { null }, ClubRange((page - 1) * 25 + 1, page * 25), open = openOnly), auth)
    }, "circles").clubs.orEmpty()

    fun getSkillsPeriods(person: String, year: Long?) =
        execute({ api().getPeriods(mobileHeaders(), year, person) }, "soft_skills/periods")

    fun getSkillsTeachers(person: String, year: Long?, period: Long) =
        execute({ api().getTeacherSubjectsForStudent(mobileHeaders(), year, person, period) }, "teacherSubjects/forStudent").teachers.orEmpty()

    fun getSkillsQuestions(year: Long?, parallel: Int?) =
        execute({ api().getQuestionsAnswers(mobileHeaders(), year, parallel) }, "survey/questionsAnswers")

    fun getSelfSurvey(person: String, year: Long?, period: Long, school: Long) =
        optional({ api().getStudentSurvey(mobileHeaders(), year, person, school, period) }, "survey/studentSurvey")

    fun getTeacherSurvey(person: String, year: Long?, period: Long, school: Long, teacher: Long) =
        optional({ api().getTeacherSurvey(mobileHeaders(), year, person, teacher, school, period) }, "survey/teacherSurvey")

    fun saveSelfSurvey(year: Long?, body: SoftSkillsSaveSurveyRequestDTO) =
        execute({ api().saveSurvey(mobileHeaders(), year, body) }, "survey", emptyBody = { Unit })

    fun deleteSelfSurvey(year: Long?, id: Long) =
        execute({ api().deleteSurvey(mobileHeaders(), year, id) }, "survey", emptyBody = { Unit })

    fun getGifts(page: Int = 1) = execute({ api().gifts(GiftQuery(GiftPage(page)), mobileHeaders()) }, "rewards/search").gifts.orEmpty()

    fun getGiftCatalogue(): List<SchoolGift> {
        val known = linkedMapOf<String, SchoolGift>()
        var page = 1
        do {
            val rows = getGifts(page++)
            val previousCount = known.size
            for (gift in rows) {
                val id = gift.id?.takeIf(String::isNotBlank) ?: continue
                known[id] = gift
            }
        } while (rows.size == GiftPage().size && previousCount < known.size)
        return known.values.toList()
    }

    fun getEnrolledClubs(student: String) = execute({
        api().enrolledClubs(student, mobileHeaders(legacyToken = true) + ("Client-Type" to "mobile"))
    }, "ae_groups").groups

    fun getStarProfile(person: String) = execute({ api().stars(person, mobileHeaders()) }, "profiles")
    fun getStarClasses(school: Long) = execute({
        api().starClasses(StarClassQuery(StarSchoolFilter(school)), mobileHeaders())
    }, "classes/search").filter { !it.uid.isNullOrBlank() && it.label.isNotBlank() }.sortedWith(compareBy({ it.grade }, { it.label }))

    fun getClassmates(uid: String) = execute({
        api().starPeople(StarPeopleQuery(StarClassFilter(uid)), mobileHeaders())
    }, "persons/search")

    fun getStarPerson(code: String) = execute({ api().starPerson(code.trim().uppercase(java.util.Locale.ROOT), mobileHeaders()) }, "persons")
    fun getStarRanking(uid: String, start: String, end: String, page: Int) = execute({
        api().starRating(StarPeopleQuery(StarClassFilter(uid, start, end), StarSort("rating", "ASC"), GiftPage(page)), mobileHeaders())
    }, "persons/rating").rows.orEmpty()

    fun getStarHistory(profile: Long, sent: Boolean, page: Int) = execute({
        api().rewardFeed(profile, if (sent) "ME" else "ALL", if (sent) "OTHERS" else "ME",
            StarHistoryQuery(GiftPage(page)), mobileHeaders())
    }, "profile/rewards").gifts

    fun getStarWorks(profile: Long, grade: Int?, won: Boolean, page: Int) = execute({
        val filter = StarWorkFilter(listOf(if (won) "WON" else "ACCESSIBLE"), grade?.let { listOf(it) })
        api().starWorks(profile, StarWorkQuery(filter, GiftPage(page, 20)), mobileHeaders())
    }, "works/search").rows.orEmpty()

    fun getStarWork(profile: Long, work: String) = execute({ api().starWork(profile, work, mobileHeaders()) }, "works/detail")

    fun claimStarWork(profile: StarProfile, work: StarWork) {
        require(work.claimable)
        execute({ createService(giftWriteHttp).claimWork(requireNotNull(profile.id), requireNotNull(work.id), mobileHeaders()) },
            "works/points", retryOn401 = false, emptyBody = { Unit })
    }

    fun claimDailyGift(profile: StarProfile) {
        require(profile.dailyGift == true)
        execute({ createService(giftWriteHttp).claimDaily(mobileHeaders()) }, "system_gift", retryOn401 = false, emptyBody = { Unit })
    }

    fun sendStarGift(profile: StarProfile, gift: SchoolGift, person: StarPerson, comment: String, privateGift: Boolean) {
        require(gift.canSend(profile, person))
        val body = StarGiftSend(comment, listOf(requireNotNull(person.id)), if (privateGift) "PRIVATE" else "PUBLIC")
        execute({ createService(giftWriteHttp).sendGift(requireNotNull(profile.id), requireNotNull(gift.id), body, mobileHeaders()) },
            "profile/rewards/send", retryOn401 = false, emptyBody = { Unit })
    }

    fun getCollegeCard(studentId: String) =
        execute({ api().collegeCard(studentId, mobileHeaders("familypom")) }, "student-card")

    fun getLesson(lesson: Long, studentId: String, personId: String, type: String) =
        execute({ api().lessonDetails(lesson, studentId, personId, type, mobileHeaders()) }, "lesson_schedule_items")

    fun attachHomework(homework: JSONObject, file: MultipartBody.Part) {
        val entry = MeshCdz.ordinaryEntry(homework) ?: throw MeshCore.MeshError(Words.MissingHomework.text, "bad-homework")
        execute({ api().attachHomework(entry, "lesson", file, mobileHeaders()) }, "homeworks/attachment", emptyBody = { Unit })
    }

    fun getRoundingLimits(studentId: String) =
        execute({ api().roundingLimits(studentId, mobileHeaders(legacyToken = true)) }, "school_settings/rounding_limits")

    private val photoStorageApi by lazy {
        createService(http.newBuilder().followRedirects(false).followSslRedirects(false)
            .retryOnConnectionFailure(false).build())
    }
    private val lessonWorkIds = mutableMapOf<Triple<String, Long, Long>, Long>()

    /** Ordinary lesson work is independent of homework completion and assessment attempts. */
    fun storeLessonPhoto(student: Long, lesson: Long, name: String, content: MultipartBody.Part, size: Long): Pair<Long, LessonPhoto> {
        require(student > 0 && lesson > 0 && size > 0)
        val key = Triple(baseUrl, student, lesson)
        val work = synchronized(lessonWorkIds) {
            lessonWorkIds.getOrPut(key) {
                execute({ api().createLessonWork(CreateLessonWork(lesson, student), mobileHeaders()) }, "student_work")
                    .id?.takeIf { it > 0 } ?: throw IllegalStateException(Words.InvalidResponseFromMesh.text)
            }
        }
        val access = execute({ api().lessonStorageAccess(work, StorageAccessRequest(), mobileHeaders()) }, "storage_access")
        val url = schoolStorageUrl(access.url)
        if (url == null || access.uuid.isNullOrBlank() || access.token.isNullOrBlank()) {
            throw IllegalStateException(Words.InvalidResponseFromMesh.text)
        }
        execute({ photoStorageApi.storeLessonPhoto(url, "Bearer ${access.token}", content) },
            "lesson_photo", retryOn401 = false, emptyBody = { Unit })
        return work to LessonPhoto(access.uuid, name, 1, size, name.substringAfterLast('.', "jpeg").lowercase(Locale.ROOT))
    }

    fun attachLessonPhoto(work: Long, photo: LessonPhoto) =
        execute({ api().attachLessonPhotos(work, LessonPhotos(listOf(photo)), mobileHeaders()) }, "lesson_photo/attach", emptyBody = { Unit })

    fun getMarkDetail(markId: String, personId: String?): MarkDetail {
        val path = "${MeshCore.Paths.MARKS}/$markId"
        return execute({ api().mark(markId, personId, markId, headers()) }, path)
    }

    fun getSubjectMarks(studentId: String?): JSONArray {
        val json = asObject({ api().subjectMarks(studentId, headers()) }, MeshCore.Paths.SUBJECT_MARKS)
        return MeshCore.payloadList(json)
    }

    /** `subject_marks` с нормализованными предметами, периодами и оценками. */
    fun getSubjectMarksDetailed(studentId: String?): JSONArray {
        val subjects = getSubjectMarks(studentId)
        val today = MeshCore.today()
        val details = try {
            rawMarks(studentId, MeshCore.schoolYearStart(today), today)
        } catch (_: MeshCore.MeshError) {
            // Period summaries remain usable when the separate list of dated marks is unavailable.
            JSONArray()
        }
        return MeshCore.normalizeSubjectMarks(subjects, details)
    }

    /** Кэш учебных годов: список статичен, повторно запрашиваем только при force. */
    private var academicYearsCache: JSONArray? = null

    /** Учебные годы для селектора итоговых оценок (ответ кэшируется на сессию). */
    fun getAcademicYears(force: Boolean = false): JSONArray {
        academicYearsCache?.takeIf { !force }?.let { return it }
        val json = asObject({ api().academicYears(headers()) }, MeshCore.Paths.ACADEMIC_YEARS)
        val years = MeshCore.normalizeAcademicYears(MeshCore.payloadList(json))
        academicYearsCache = years
        return years
    }

    /**
     * Итоговые оценки за учебный год.
     * Для прошлых лет МЭШ просит `is_year_marks_only=true`, чтобы вернуть только годовые.
     */
    fun getFinalMarks(
        personId: String?,
        studentId: String?,
        academicYearId: String,
        yearOnly: Boolean = false
    ): JSONArray {
        val json = asObject(
            {
                api().finalMarks(
                    personId,
                    studentId,
                    academicYearId,
                    if (yearOnly) "true" else null,
                    headers()
                )
            },
            MeshCore.Paths.FINAL_MARKS
        )
        return MeshCore.normalizeFinalMarks(json)
    }

    fun getHomeworks(studentId: String?, from: String, to: String): List<JSONObject> {
        val json = asObject({ api().homeworks(studentId, from, to, headers()) }, MeshCore.Paths.HOMEWORKS)
        val list = MeshCore.payloadList(json)
        return (0 until list.length()).mapNotNull {
            list.optJSONObject(it)?.let { item -> MeshCore.normalizeHomework(item) }
        }
    }

    /** Changes the manual checkbox of an ordinary homework entry. */
    fun setOrdinaryHomeworkDone(homework: JSONObject, done: Boolean): Boolean {
        val entry = MeshCdz.ordinaryEntry(homework) ?: throw MeshCore.MeshError(Words.MissingHomework.text, "bad-homework")
        val kind = homework.optString("entryType").ifBlank { "OO" }.uppercase(Locale.US)
        val path = MeshCore.Paths.homeworkDone(entry)
        val response = execute({
            if (done) api().markHomeworkDone(entry, kind, headers())
            else api().clearHomeworkDone(entry, kind, headers())
        }, path, emptyBody = { ru.mesh.foss.data.model.HomeworkCompletion() })
        return response.success ?: true
    }

    fun getSchedule(studentId: String?, date: String = MeshCore.today()): JSONArray {
        val json = asObject({ api().schedule(studentId, date, headers()) }, MeshCore.Paths.SCHEDULE)
        return MeshCore.normalizeSchedule(json, date)
    }

    // ------------------------------------------------------------------ ЦДЗ ----

    /**
     * LRS иногда отвечает 401, если рядом с Bearer-токеном пришёл `Profile-Id`
     * от родительского профиля. Веб-дневник для этого запроса профиль не шлёт,
     * поэтому пробуем несколько совместимых наборов заголовков.
     */
    private fun lrsHeaders(
        includeAuthToken: Boolean = true,
        authTokenOnly: Boolean = false,
        profileId: String? = null
    ): Map<String, String> {
        val base = headers(includeAuthToken = includeAuthToken) - "Profile-Id"
        val withProfile = if (profileId.isNullOrBlank()) base else base + ("Profile-Id" to profileId)
        return if (authTokenOnly) withProfile - "Authorization" else withProfile
    }

    /**
     * Статус выполнения материала из LRS (§6).
     * @param homeworkEntryId именно `homework_entry_id` — он же `work_id`.
     */
    fun getMaterialResult(materialId: String?, personId: String?, homeworkEntryId: String?): JSONObject {
        val material = materialId?.trim().orEmpty()
        val person = personId?.trim().orEmpty()
        val entry = homeworkEntryId?.trim().orEmpty()
        if (material.isBlank() || person.isBlank() || entry.isBlank()) {
            throw MeshCore.MeshError(Words.MissingHomeworkMaterial.text, "bad-material")
        }
        val context = MeshCdz.lrsContext(material, person, entry)
        // Карты заголовков нельзя собирать заранее: после refresh токен в
        // MeshClient меняется, и повтор внутри execute должен получить уже
        // новый Authorization/Auth-Token. Поэтому каждая попытка строит
        // заголовки заново.
        val variants: List<() -> Map<String, String>> = listOf(
            { lrsHeaders() },
            { lrsHeaders(profileId = person) },
            { lrsHeaders(includeAuthToken = false) },
            { lrsHeaders(authTokenOnly = true) },
            { headers() }
        )
        var lastAuthError: MeshCore.MeshError? = null
        variants.forEachIndexed { index, variant ->
            try {
                val json = toObject(
                    execute(
                        { api().materialResult(context, 20, variant()) },
                        MeshCore.Paths.LRS_RESULTS,
                        // Первая попытка может обновить протухший токен.
                        retryOn401 = index == 0
                    )
                )
                if (index > 0) MeshLog.log("CDZ", "result: LRS подошёл вариант заголовков ${index + 1}")
                return MeshCdz.normalizeLrsResults(json)
            } catch (error: MeshCore.MeshError) {
                if (error.code != "unauthorized" && error.code != "forbidden") throw error
                lastAuthError = error
                MeshLog.log("CDZ", "result: LRS HTTP ${error.status} вариант ${index + 1}")
            }
        }
        throw lastAuthError
            ?: MeshCore.MeshError(Words.Unauthorised.text, "unauthorized", 401)
    }

    /**
     * Всё, что нужно карточке ДЗ про ЦДЗ: расширенные данные и статус каждого
     * материала. Запросы LRS идут параллельно (по одному на материал, как в вебе).
     *
     * @return JSONObject `{ <uuid>: { …карточка §5…, result: {…} | null, resultError: "…" } }`.
     *   Ошибка одного запроса не роняет остальные.
     */
    fun getCdzStatus(homework: JSONObject, personId: String?): JSONObject {
        val all = homework.optJSONArray("materials") ?: JSONArray()
        val cdz = (0 until all.length())
            .mapNotNull { all.optJSONObject(it) }
            .filter { it.optBoolean("isCdz") && it.optString("uuid").isNotBlank() }
        val out = JSONObject()
        if (cdz.isEmpty()) return out
        val entryId = homework.optString("homeworkEntryId")
        val pool = java.util.concurrent.Executors.newFixedThreadPool(minOf(4, cdz.size))
        try {
            val resultFutures = cdz.associate { material ->
                val uuid = material.optString("uuid")
                uuid to pool.submit<Result<JSONObject>> {
                    runCatching { getMaterialResult(uuid, personId, entryId) }
                }
            }
            cdz.forEach { material ->
                val uuid = material.optString("uuid")
                val card = JSONObject().put("uuid", uuid)
                    .put("partnerName", material.optString("partnerName"))
                    .put("description", material.optString("description"))
                val result = resultFutures[uuid]?.get()
                result?.getOrNull()?.let { card.put("result", it) }
                result?.exceptionOrNull()?.let { card.put("resultError", MeshCore.describeError(it)) }
                out.put(uuid, card)
            }
        } finally {
            pool.shutdown()
        }
        return out
    }

    // ------------------------------------------------------------- ОЛИМПИАДЫ ----

    /** Справочники публичного раздела: кэшируются на время сессии. */
    @Volatile
    private var olympiadDictionariesCache: OlympiadDictionaries? = null

    /**
     * Список олимпиад.
     * @param showParticipantContests true — «Мои олимпиады», false — «Все олимпиады».
     */
    fun getOlympiadOverview(
        showParticipantContests: Boolean,
        searchString: String = "",
        page: Int = 0,
        size: Int = 20,
        subjectIds: List<String> = emptyList(),
        stageCodes: List<String> = emptyList(),
        parallelIds: List<String> = emptyList(),
        years: List<Int>? = null,
        includeCurrent: Boolean = true,
        includeFuture: Boolean = true,
        includeCompleted: Boolean = true,
    ): OlympiadOverviewResponse {
        val request = OlympiadOverviewRequest(
            page = OlympiadPageRequest(number = page.coerceAtLeast(0), size = size.coerceIn(1, 50)),
            searchString = searchString.trim(),
            subjectIds = subjectIds.distinct(),
            stageCodes = stageCodes.distinct(),
            parallelIds = parallelIds.distinct(),
            years = (years ?: listOf(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)))
                .distinct(),
            includeCurrent = includeCurrent,
            includeFuture = includeFuture,
            includeCompleted = includeCompleted,
            showParticipantContests = showParticipantContests,
        )
        return execute(
            { olympiadApi().overview(request, olympiadHeaders()) },
            "/api/contests/exec/v1/contests/overview"
        )
    }

    fun getOlympiadSubjects(): List<OlympiadDictionaryItem> =
        execute({ olympiadApi().subjects(olympiadHeaders()) }, "/api/contests/exec/v1/subjects")
            .orEmpty()

    fun getOlympiadParallels(): List<OlympiadDictionaryItem> =
        execute({ olympiadApi().parallels(olympiadHeaders()) }, "/api/contests/exec/v1/parallels")
            .orEmpty()

    fun getOlympiadStages(): List<OlympiadDictionaryItem> =
        execute({ olympiadApi().stages(olympiadHeaders()) }, "/api/contests/exec/v1/contests/stages")
            .orEmpty()

    fun getOlympiadLevels(): List<OlympiadDictionaryItem> =
        execute({ olympiadApi().levels(olympiadHeaders()) }, "/api/contests/exec/v1/contests/levels")
            .orEmpty()

    fun getOlympiadYears(): List<Int> =
        execute({ olympiadApi().years(olympiadHeaders()) }, "/api/contests/exec/v1/years")

    /** Все справочники одним вызовом; запросы идут параллельно, как в вебе. */
    fun getOlympiadDictionaries(force: Boolean = false): OlympiadDictionaries {
        olympiadDictionariesCache?.takeIf { !force }?.let { return it }
        val pool = java.util.concurrent.Executors.newFixedThreadPool(5)
        try {
            val subjects = pool.submit<List<OlympiadDictionaryItem>> { getOlympiadSubjects() }
            val parallels = pool.submit<List<OlympiadDictionaryItem>> { getOlympiadParallels() }
            val stages = pool.submit<List<OlympiadDictionaryItem>> { getOlympiadStages() }
            val levels = pool.submit<List<OlympiadDictionaryItem>> { getOlympiadLevels() }
            // Новый справочник не должен ронять уже работающие фильтры, если
            // конкретная версия API ещё не отдаёт `/years`.
            val years = pool.submit<List<Int>> {
                runCatching { getOlympiadYears() }.getOrDefault(emptyList())
            }
            val result = OlympiadDictionaries(
                subjects = subjects.get().orEmpty(),
                parallels = parallels.get().orEmpty(),
                stages = stages.get().orEmpty(),
                levels = levels.get().orEmpty(),
                years = years.get().orEmpty().sortedDescending(),
            )
            olympiadDictionariesCache = result
            return result
        } finally {
            pool.shutdown()
        }
    }

    fun getOlympiadDetail(contestId: String): OlympiadDetail {
        val id = requireContestId(contestId)
        return execute(
            { olympiadApi().detail(id, olympiadHeaders()) },
            "/api/contests/exec/v1/contests/$id"
        )
    }

    fun getOlympiadParticipant(contestId: String): OlympiadParticipant? {
        val id = requireContestId(contestId)
        return optional(
            { olympiadApi().participant(id, olympiadHeaders()) },
            "/api/contests/exec/v1/contests/$id/participant"
        )
    }

    fun getOlympiadRecommendation(contestId: String): OlympiadRecommendation? {
        val id = requireContestId(contestId)
        return optional(
            { olympiadApi().recommendation(id, olympiadHeaders()) },
            "/api/contests/exec/v1/contests/$id/recommendation"
        )
    }

    fun getOlympiadResult(contestId: String): OlympiadResult? {
        val id = requireContestId(contestId)
        return optional(
            { olympiadApi().result(id, olympiadHeaders()) },
            "/api/contests/exec/v1/contests/$id/result"
        )
    }

    /**
     * Разворачивает `detailsUrl` результата в ссылку на попытку.
     *
     * Веб-приложение сначала делает авторизованный GET по `detailsUrl`,
     * получает `{ "link": … }` и открывает страницу. Приложение берёт из
     * этой ссылки ID и показывает тот же результат нативно. Прямое открытие
     * `detailsUrl` показывало пользователю JSON/ошибку API.
     */
    fun getOlympiadDetailsLink(detailsUrl: String): String? {
        val raw = detailsUrl.trim()
        if (raw.isBlank()) return null
        return optional(
            { olympiadApi().detailsLink(olympiadAbsoluteUrl(raw), olympiadHeaders()) },
            "/api/contests/exec/v1/contests/.../result/.../url-details/link"
        )?.link?.takeIf { it.isNotBlank() }
    }

    private fun olympiadAbsoluteUrl(raw: String): String {
        val base = baseUrl.trimEnd('/')
        return when {
            raw.startsWith("http://") || raw.startsWith("https://") -> raw
            raw.startsWith("/") -> base + raw
            raw.startsWith("api/") -> "$base/$raw"
            else -> "$base/api/contests/exec/v1/$raw"
        }
    }

    private fun requireContestId(contestId: String): String {
        val id = contestId.trim()
        if (id.isBlank()) throw MeshCore.MeshError(Words.OlympiadUnavailable.text, "bad-olympiad")
        return id
    }

    // ------------------------------------------------------------- ПОРТФОЛИО ----

    fun getPortfolioContext(): PortfolioContext =
        execute({ portfolioApi().context(portfolioHeaders()) }, "/portfolio/app/portfolio/users/context/")
            .data
            ?: throw MeshCore.MeshError(Words.PortfolioUnavailable.text, "invalid-json")

    fun getPortfolioWidgets(personId: String): List<PortfolioWidget> =
        execute(
            { portfolioApi().widgets(requirePortfolioPersonId(personId), portfolioHeaders()) },
            "/portfolio/app/persons/.../widgets/list"
        ).data.orEmpty()

    fun getPortfolioEvents(personId: String, size: Int = PORTFOLIO_LIST_SIZE): List<PortfolioEvent> =
        execute(
            { portfolioApi().events(requirePortfolioPersonId(personId), size, portfolioHeaders()) },
            "/portfolio/app/persons/.../events/list"
        ).data.orEmpty()

    fun getPortfolioRewards(personId: String, size: Int = PORTFOLIO_LIST_SIZE): List<PortfolioReward> =
        execute(
            { portfolioApi().rewards(requirePortfolioPersonId(personId), size, portfolioHeaders()) },
            "/portfolio/app/persons/.../rewards/list"
        ).data.orEmpty()

    fun getPortfolioFinalMarks(personId: String): List<PortfolioFinalYear> =
        execute(
            { portfolioApi().finalMarks(requirePortfolioPersonId(personId), portfolioHeaders()) },
            "/portfolio/app/persons/.../academic-performance/final-mark"
        ).data.orEmpty()

    fun getPortfolioAverageMark(personId: String): PortfolioAverageMark? =
        execute(
            { portfolioApi().averageMark(requirePortfolioPersonId(personId), portfolioHeaders()) },
            "/portfolio/app/persons/.../v2/academic-performance/average-mark"
        ).data

    fun getPortfolioDiagnostics(personId: String): List<PortfolioDiagnosticYear> =
        execute(
            { portfolioApi().diagnostics(requirePortfolioPersonId(personId), 2, portfolioHeaders()) },
            "/portfolio/app/persons/.../independent-diagnostic-grouped"
        ).data.orEmpty()

    fun getPortfolioEmployments(personId: String, size: Int = PORTFOLIO_LIST_SIZE): List<PortfolioEmployment> =
        execute(
            { portfolioApi().employments(requirePortfolioPersonId(personId), size, portfolioHeaders()) },
            "/portfolio/app/persons/.../employments/list"
        ).data.orEmpty()

    fun getPortfolioCulturalVisits(personId: String, size: Int = PORTFOLIO_LIST_SIZE): List<PortfolioCulturalVisit> =
        execute(
            { portfolioApi().cultural(requirePortfolioPersonId(personId), size, portfolioHeaders()) },
            "/portfolio/app/persons/.../cultural/list"
        ).data.orEmpty()

    private fun requirePortfolioPersonId(personId: String): String {
        val id = personId.trim()
        if (id.isBlank()) throw MeshCore.MeshError(Words.PortfolioUnavailable.text, "bad-portfolio")
        return id
    }

    // ------------------------------------------------------------------ ЕДА ----

    /**
     * Дополнительные заголовки для API питания: в отличие от остальных методов,
     * методы `/api/food/...` ожидают токен ещё и в cookie `aupd_token` (как веб-страница).
     */
    private fun foodHeaders(): Map<String, String> {
        val current = token?.takeIf { it.isNotBlank() } ?: return emptyMap()
        return mapOf("Cookie" to "aupd_token=$current")
    }

    /** `clientId` в API питания — это JSON-объект `{"personId":"<guid>"}`. */
    private fun clientIdParam(personId: String): String =
        gson.toJson(MealClientId(personId))

    private fun requirePersonId(personId: String?): String {
        val id = personId?.trim().orEmpty()
        if (id.isBlank()) throw MeshCore.MeshError(Words.SelectAStudentToViewMeals.text, "bad-food")
        return id
    }

    /** Состояние питания: доступность предзаказа, адрес столовой, неделя питания. */
    fun getFoodState(personId: String?): JSONObject {
        val id = requirePersonId(personId)
        val json = asObject(
            { api().foodState(clientIdParam(id), headers(foodHeaders(), includeAuthToken = false)) },
            MeshCore.Paths.FOOD_STATE
        )
        return MeshCore.normalizeFoodState(json)
    }

    /** Баланс лицевого счёта (рубли-копейки) по ученику. */
    fun getFoodBalance(personId: String?): JSONArray {
        val id = requirePersonId(personId)
        val clientIds = gson.toJson(listOf(MealClientId(id)))
        val json = asObject(
            { api().foodBalance(clientIds, headers(foodHeaders(), includeAuthToken = false)) },
            MeshCore.Paths.FOOD_BALANCE
        )
        return MeshCore.normalizeFoodBalance(MeshCore.payloadList(json))
    }

    /** Меню комплексных обедов на диапазон дат (обычно один день). */
    fun getFoodMenu(personId: String?, from: String, to: String): JSONArray {
        val id = requirePersonId(personId)
        val json = asObject(
            { api().foodMenu(clientIdParam(id), from, to, "in", headers(foodHeaders(), includeAuthToken = false)) },
            MeshCore.Paths.FOOD_MENU
        )
        return MeshCore.normalizeFoodMenu(MeshCore.payloadList(json))
    }

    /** Заказы (предзаказы) питания на диапазон дат. */
    fun getFoodOrders(personId: String?, from: String, to: String): JSONArray {
        val id = requirePersonId(personId)
        val json = asObject(
            { api().foodOrders(clientIdParam(id), from, to, 50, headers(foodHeaders(), includeAuthToken = false)) },
            MeshCore.Paths.FOOD_ORDERS
        )
        return json?.optJSONArray("orders") ?: JSONArray()
    }

    // ---------------------------------------------------------- посещаемость ----

    /** Пропуски/причины по дням: `family/web/v1/attendance`. */
    fun getAttendance(studentId: String?, from: String, to: String): AttendanceResponse {
        val id = studentId?.trim().orEmpty()
        if (id.isBlank()) throw MeshCore.MeshError(Words.SelectAStudentToViewAttendance.text, "bad-student")
        return execute({ api().attendance(id, from, to, headers()) }, MeshCore.Paths.ATTENDANCE)
    }

    /** Фактические входы/выходы: `pass/entrances/v1/visit_durations`. */
    fun getVisitDurations(personId: String?, from: String, to: String): VisitDurationsResponse {
        val id = personId?.trim().orEmpty()
        if (id.isBlank()) throw MeshCore.MeshError(Words.SelectAStudentToViewAttendance.text, "bad-student")
        // Шлюз pass/entrances отвечает 401, если пришли ОБА заголовка
        // Authorization и Auth-Token, и принимает любой из них по отдельности
        // (проверено на school.mos.ru). Поэтому здесь — только Bearer.
        return execute(
            { api().visitDurations(id, from, to, headers(includeAuthToken = false)) },
            MeshCore.Paths.VISIT_DURATIONS
        )
    }

    /** Имя ученика по personId (с кэшем — на класс обычно один запрос на человека). */
    fun getName(personId: String?): String {
        val key = personId?.trim().orEmpty()
        if (key.isEmpty()) return Words.UnknownStudent.text
        synchronized(nameCache) {
            nameCache[key]?.takeIf { it.isNotBlank() }?.let { return it }
        }
        val name = try {
            val json = asObject({ api().profileById(key, headers()) }, MeshCore.Paths.PROFILE_BY_ID)
                ?: throw MeshCore.MeshError(Words.EmptyProfile.text, "invalid-json")
            val first = MeshCore.asString(MeshCore.firstDefined(json.opt("firstName"), json.opt("first_name")))
            val last = MeshCore.asString(MeshCore.firstDefined(json.opt("lastName"), json.opt("last_name")))
            // Как в веб-версии: «Даниил Б», а не «Б Даниил».
            listOf(first, last)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .ifBlank {
                    MeshCore.asString(MeshCore.firstDefined(json.opt("name"), json.opt("fio")))
                }
        } catch (error: Exception) {
            ""
        }
        // Ошибки и заглушки не кэшируем: иначе имя навсегда останется битым.
        if (name.isBlank()) return Words.Unnamed.text
        synchronized(nameCache) { nameCache[key] = name }
        onName?.invoke(key, name)
        return name
    }

    fun getNames(personIds: List<String>): Map<String, String> {
        val ids = personIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val result = java.util.Collections.synchronizedMap(linkedMapOf<String, String>())
        if (ids.isEmpty()) return result
        val pool = java.util.concurrent.Executors.newFixedThreadPool(minOf(6, ids.size))
        try {
            ids.forEach { id ->
                pool.execute {
                    val name = getName(id)
                    synchronized(result) { result[id] = name }
                }
            }
        } finally {
            pool.shutdown()
        }
        pool.awaitTermination(2, java.util.concurrent.TimeUnit.MINUTES)
        return LinkedHashMap(result)
    }

    /** Полная таблица рейтинга с именами и сводкой — то, что показывает вкладка «Рейтинг». */
    fun getRankBoard(
        personId: String?,
        date: String = MeshCore.today(),
        subjectId: String? = null,
        subjectName: String? = null,
        names: Map<String, String> = emptyMap(),
        monthly: Boolean = false
    ): JSONObject {
        val members = getRank(personId, date, subjectId)
        val ids = (0 until members.length())
            .mapNotNull { members.optJSONObject(it)?.optString("personId")?.takeIf { id -> id.isNotBlank() } }
        val resolved = LinkedHashMap<String, String>()
        synchronized(nameCache) { resolved.putAll(nameCache) }
        resolved.putAll(names)
        val missing = ids.filter { id ->
            val cached = resolved[id]
            cached.isNullOrBlank() || cached.startsWith("Ученик ") || cached == "Без имени"
        }
        if (missing.isNotEmpty()) {
            getNames(missing).forEach { (id, name) -> resolved[id] = name }
        }
        val rows = MeshCore.buildRankTable(members, resolved, personId, monthly)
        return JSONObject()
            .put("rows", rows)
            .put("summary", MeshCore.summarizeRank(rows, personId))
            .put("date", date)
            .put("subjectId", subjectId ?: JSONObject.NULL)
            .put("subjectName", subjectName ?: JSONObject.NULL)
            .put("period", if (monthly) "month" else "year")
    }
}
