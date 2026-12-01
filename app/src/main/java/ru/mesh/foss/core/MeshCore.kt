package ru.mesh.foss.core

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Ядро работы с API МЭШ (school.mos.ru) для Android.
 *
 * Файл намеренно не зависит от классов Android: только org.json и java.*.
 * Благодаря этому его можно проверять обычными JVM-тестами (app/src/test)
 * без эмулятора.
 */
object MeshCore {

    const val HOST = "https://school.mos.ru"
    const val ROLE_ID = "1"
    const val SUBSYSTEM = "familyweb"
    const val SUBSYSTEM_ID = "2"
    const val PROFILE_TYPE = "student"

    const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/147.0.0.0 Mobile Safari/537.36"

    object Paths {
        const val PROFILE = "/api/family/web/v1/profile"
        const val PROFILE_BY_ID = "/api/gamification/v1/profiles"
        const val SUBJECTS = "/api/ej/rating/v1/rank/subjects"
        const val RANK = "/api/ej/rating/v1/rank/class"
        const val MARKS = "/api/family/web/v1/marks"
        const val SUBJECT_MARKS = "/api/family/web/v1/subject_marks"
        const val FINAL_MARKS = "/api/family/web/v1/final_marks/v2"
        const val ACADEMIC_YEARS = "/api/ej/core/family/v1/academic_years"
        const val HOMEWORKS = "/api/family/web/v1/homeworks"
        const val HOMEWORK_LAUNCH = "/api/ej/partners/v1/homeworks/launch"

        /** ЦДЗ: расширенные карточки материалов (ссылки, издатель, описание) — POST. */
        const val ADDITIONAL_MATERIALS = "/api/family/materials/v1/additional_materials"

        /** ЦДЗ: статус выполнения материала из LRS (xAPI). */
        const val LRS_RESULTS = "/api/lrs/v2/results"

        /** Карточка урока с ДЗ и материалами. */
        const val LESSON_SCHEDULE_ITEMS = "/api/family/web/v1/lesson_schedule_items"

        /** Отметка домашнего задания «выполнено» (POST) / снятие отметки (DELETE). */
        fun homeworkDone(entryStudentId: String): String = "$HOMEWORKS/$entryStudentId/done"
        const val SCHEDULE = "/api/family/web/v1/schedule"
        const val ATTENDANCE = "/api/family/web/v1/attendance"
        const val VISIT_DURATIONS = "/api/pass/entrances/v1/visit_durations"
        const val TOKEN_REFRESH = "/v2/token/refresh"
        const val USER_INFO = "/v3/userinfo"

        /** Питание (ЕДА): состояние, баланс, заказы и меню комплексных обедов. */
        const val FOOD_STATE = "/api/food/meals/v3/clients/allowed-food-state"
        const val FOOD_BALANCE = "/api/food/meals/v3/clients/balance"
        const val FOOD_ORDERS = "/api/food/meals/v3/orders"
        const val FOOD_MENU = "/api/food/meals/v3/menu/complexes"
    }

    /** Страница, после входа на которую МЭШ выдаёт свежий токен. */
    fun loginUrl(): String = "$HOST${Paths.TOKEN_REFRESH}?roleId=$ROLE_ID&subsystem=$SUBSYSTEM_ID"

    // ------------------------------------------------------------------ ошибки --

    class MeshError(
        message: String,
        val code: String = "error",
        val status: Int = 0,
        cause: Throwable? = null
    ) : Exception(message, cause)

    /** Человеческое описание ошибки для интерфейса (те же формулировки, что в desktop-версии). */
    fun describeError(error: Throwable): String = when {
        error !is MeshError -> error.message ?: error.toString()
        error.code == "network" -> Words.CannotReachSchoolMosRuCheckYourConnection.text
        error.code == "timeout" -> Words.MeshTimedOutTryAgain.text
        error.code == "unauthorized" -> Words.InvalidOrExpiredTokenSignInAgain.text
        error.code == "forbidden" -> Words.AccessDeniedTrySigningInAsAParent.text
        error.code == "not-found" -> Words.UnavailableInYourRegion.text
        error.code == "bad-token" -> Words.InvalidMeshTokenFormat.text
        error.code == "invalid-json" -> Words.UnexpectedMeshResponseTrySigningInAgain.text
        error.code.startsWith("http-") -> Words.MeshServerErrorTryLater(error.status)
        else -> error.message ?: Words.UnknownError.text
    }

    // --------------------------------------------------------------- заголовки --

    fun baseHeaders(): Map<String, String> = mapOf(
        "Accept" to "application/json, text/plain, */*",
        "Accept-Language" to "ru-RU,ru;q=0.9",
        "Content-Type" to "application/json;charset=UTF-8",
        "Profile-Type" to PROFILE_TYPE,
        "User-Agent" to USER_AGENT,
        "X-Mes-RoleId" to ROLE_ID,
        "X-Mes-Subsystem" to SUBSYSTEM
    )

    /**
     * МЭШ понимает оба заголовка: и Authorization, и Auth-Token.
     *
     * [includeAuthToken] = false нужен для API питания (`/api/food/...`):
     * его шлюз отвечает 401, если в запросе есть `Auth-Token`, и принимает
     * только `Authorization: Bearer`.
     */
    fun authHeaders(
        token: String?,
        profileId: String?,
        includeAuthToken: Boolean = true
    ): Map<String, String> {
        val headers = mutableMapOf<String, String>()
        if (!token.isNullOrBlank()) {
            headers["Authorization"] = "Bearer $token"
            if (includeAuthToken) headers["Auth-Token"] = token
        }
        if (!profileId.isNullOrBlank()) headers["Profile-Id"] = profileId
        return headers
    }

    // -------------------------------------------------------------------- токен --

    private val TOKEN_KEY_RE =
        Regex("^(token|access_token|accessToken|auth_token|authToken|auth-token|bearer|jwt)$", RegexOption.IGNORE_CASE)
    private val JWT_RE = Regex("eyJ[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{5,}")
    private val JWT_FULL_RE = Regex("^eyJ[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{5,}$")
    private val OPAQUE_RE = Regex("^[A-Za-z0-9._~+/=-]{24,}$")

    /** Похоже ли значение на токен МЭШ (JWT или длинная строка). */
    fun looksLikeToken(value: String?): Boolean {
        val text = value?.trim() ?: return false
        if (text.length < 20 || text.any { it.isWhitespace() }) return false
        if (JWT_RE.containsMatchIn(text)) return true
        return OPAQUE_RE.matches(text) && text.any { it.isLetter() } && text.any { it.isDigit() }
    }

    /**
     * Строка целиком — это токен (а не текст, внутри которого он встречается).
     * Нужно при разборе ответов входа: JSON/HTML с токеном внутри не должен
     * приниматься за сам токен.
     */
    fun isWholeToken(value: String?): Boolean {
        val text = value?.trim() ?: return false
        if (text.length < 20 || text.any { it.isWhitespace() }) return false
        if (JWT_FULL_RE.matches(text)) return true
        return OPAQUE_RE.matches(text) && text.any { it.isLetter() } && text.any { it.isDigit() }
    }

    /** Поиск токена в JSON-объекте по «говорящим» ключам. */
    fun extractTokenFromJson(node: Any?, depth: Int = 0): String? {
        if (node == null || depth > 6) return null
        when (node) {
            is String -> return if (looksLikeToken(node)) node.trim() else null
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    extractTokenFromJson(node.opt(i), depth + 1)?.let { return it }
                }
            }
            is JSONObject -> {
                for (key in node.keys()) {
                    if (TOKEN_KEY_RE.matches(key)) {
                        val value = node.optString(key)
                        if (looksLikeToken(value)) return value.trim()
                    }
                }
                for (key in node.keys()) {
                    extractTokenFromJson(node.opt(key), depth + 1)?.let { return it }
                }
            }
        }
        return null
    }

    /** Поиск токена в тексте: JSON, HTML или голая строка. */
    fun extractTokenFromText(text: String?): String? {
        val source = text?.trim() ?: return null
        if (source.isEmpty()) return null
        if (isWholeToken(source)) return source
        runCatching { extractTokenFromJson(JSONObject(source)) }.getOrNull()?.let { return it }
        runCatching { extractTokenFromJson(JSONArray(source)) }.getOrNull()?.let { return it }
        Regex("\"(?:token|access_token|accessToken|auth_token|authToken)\"\\s*[:=]\\s*\"([^\"]{16,})\"", RegexOption.IGNORE_CASE)
            .find(source)?.groupValues?.get(1)?.let { if (looksLikeToken(it)) return it }
        JWT_RE.find(source)?.value?.let { return it }
        return null
    }

    /** Поиск токена в URL (query или hash). */
    fun extractTokenFromUrl(url: String?): String? {
        val source = url ?: return null
        val patterns = listOf(
            Regex("[?#&]token=([^&#\\s]+)", RegexOption.IGNORE_CASE),
            Regex("[?#&]access_token=([^&#\\s]+)", RegexOption.IGNORE_CASE),
            Regex("[?#&]auth_token=([^&#\\s]+)", RegexOption.IGNORE_CASE)
        )
        for (pattern in patterns) {
            val match = pattern.find(source) ?: continue
            val decoded = runCatching { java.net.URLDecoder.decode(match.groupValues[1], "UTF-8") }.getOrNull()
                ?: match.groupValues[1]
            if (looksLikeToken(decoded)) return decoded
            extractTokenFromText(decoded)?.let { return it }
        }
        if (source.contains('#')) {
            val hash = source.substringAfter('#')
            if (looksLikeToken(hash)) return hash.trim()
        }
        return null
    }

    /** Универсальный поиск: URL → JSON/текст. */
    fun extractToken(source: String?): String? =
        extractTokenFromUrl(source) ?: extractTokenFromText(source)

    /** Разбор полезной нагрузки JWT без проверки подписи (для отображения). */
    fun decodeJwt(token: String?): JSONObject? {
        val parts = token?.split(".") ?: return null
        if (parts.size < 2) return null
        return runCatching {
            val payload = parts[1].replace('-', '+').replace('_', '/')
            val padded = payload + "=".repeat((4 - payload.length % 4) % 4)
            val bytes = android.util.Base64.decode(padded, android.util.Base64.DEFAULT)
            JSONObject(String(bytes, Charsets.UTF_8))
        }.getOrNull() ?: runCatching {
            val payload = parts[1].replace('-', '+').replace('_', '/')
            val padded = payload + "=".repeat((4 - payload.length % 4) % 4)
            JSONObject(String(java.util.Base64.getDecoder().decode(padded), Charsets.UTF_8))
        }.getOrNull()
    }

    /** "abcdef…yz12" — токен показываем только частично. */
    fun maskToken(token: String?): String {
        val text = token ?: return "—"
        if (text.length <= 12) return "•".repeat(text.length)
        return text.take(6) + "…" + text.takeLast(4)
    }

    /** Сведения о токене для экрана «Профиль». */
    fun describeToken(token: String?): JSONObject {
        val result = JSONObject()
        if (token.isNullOrBlank()) {
            result.put("present", false)
            result.put("kind", "none")
            result.put("mask", "—")
            return result
        }
        val jwt = decodeJwt(token)
        result.put("present", true)
        result.put("kind", if (jwt != null) "jwt" else "opaque")
        result.put("mask", maskToken(token))
        result.put("length", token.length)
        if (jwt != null) {
            if (jwt.has("exp")) result.put("expiresAt", jwt.optLong("exp") * 1000)
            if (jwt.has("iat")) result.put("issuedAt", jwt.optLong("iat") * 1000)
            if (jwt.has("sub")) result.put("subjects", jwt.optString("sub"))
        }
        val expiresAt = if (result.has("expiresAt")) result.optLong("expiresAt") else 0L
        result.put("expired", expiresAt > 0 && expiresAt < System.currentTimeMillis())
        return result
    }

    // ----------------------------------------------------------------- данные ----

    fun asString(value: Any?): String = when (value) {
        null, JSONObject.NULL -> ""
        is String -> value
        is Double -> if (value == Math.floor(value) && !value.isInfinite()) value.toLong().toString() else value.toString()
        else -> value.toString()
    }

    fun asNullableDouble(value: Any?): Double? = when (value) {
        null, JSONObject.NULL -> null
        is Number -> value.toDouble()
        is String -> value.replace(',', '.').trim().toDoubleOrNull()
        else -> null
    }

    fun asNullableInt(value: Any?): Int? = asNullableDouble(value)?.toInt()

    fun asBool(value: Any?): Boolean = when (value) {
        null, JSONObject.NULL -> false
        is Boolean -> value
        is Number -> value.toDouble() != 0.0
        is String -> value.trim().lowercase() in listOf("true", "1", "да", "yes")
        else -> false
    }

    fun firstDefined(vararg values: Any?): Any? {
        for (value in values) {
            if (value != null && value != JSONObject.NULL && !(value is String && value.isBlank())) return value
        }
        return null
    }

    fun round(value: Double?, digits: Int = 2): Double? {
        if (value == null) return null
        val factor = Math.pow(10.0, digits.toDouble())
        return Math.round(value * factor) / factor
    }

    fun mean(values: List<Double>): Double? = if (values.isEmpty()) null else values.sum() / values.size

    fun median(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2.0
    }

    /** Место значения в списке (1 — лучшее). */
    fun placeOf(values: List<Double>, value: Double?): Int? {
        if (value == null || values.isEmpty()) return null
        return values.count { it > value + 1e-9 } + 1
    }

    fun gradeColor(mark: Double?): String = when {
        mark == null -> "none"
        Math.round(mark).toInt() >= 5 -> "green"
        Math.round(mark).toInt() == 4 -> "yellow"
        Math.round(mark).toInt() == 3 -> "orange"
        else -> "red"
    }

    fun placeColor(place: Int?, total: Int?): String {
        if (place == null || total == null || total == 0) return "none"
        val share = place.toDouble() / total
        return when {
            share <= 0.15 -> "green"
            share <= 0.4 -> "yellow"
            share <= 0.7 -> "orange"
            else -> "red"
        }
    }

    fun trendDirection(current: Double?, previous: Double?, epsilon: Double = 0.005): Int {
        if (current == null || previous == null) return 0
        if (current - previous > epsilon) return 1
        if (previous - current > epsilon) return -1
        return 0
    }

    /** Гистограмма средних баллов класса (по умолчанию 2.0 … 5.0 шагом 0.5). */
    fun histogram(values: List<Double>, from: Double = 2.0, to: Double = 5.0, step: Double = 0.5): JSONArray {
        val buckets = JSONArray()
        if (step <= 0) return buckets
        // Последний интервал начинается в to - step: иначе появляется пустая корзина «to–to».
        var edge = to - step
        while (edge >= from - 1e-9) {
            val upper = minOf(edge + step, to)
            val isTop = upper >= to - 1e-9
            val count = values.count { it >= edge - 1e-9 && (if (isTop) it <= upper + 1e-9 else it < upper - 1e-9) }
            buckets.put(
                JSONObject()
                    .put("from", round(edge, 2))
                    .put("to", round(upper, 2))
                    .put("label", "${round(edge, 1)}–${round(upper, 1)}")
                    .put("count", count)
            )
            edge -= step
        }
        return buckets
    }

    fun personName(last: String?, first: String?, middle: String?): String =
        listOfNotNull(last, first, middle)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")

    /** Телефон вида 9771429362 / 79771429362 -> +7 (977) 142-93-62. */
    fun formatPhone(raw: String?): String {
        val digits = raw.orEmpty().filter { it.isDigit() }
        return when {
            digits.length == 11 && (digits[0] == '7' || digits[0] == '8') ->
                "+7 (${digits.substring(1, 4)}) ${digits.substring(4, 7)}-${digits.substring(7, 9)}-${digits.substring(9, 11)}"
            digits.length == 10 ->
                "+7 (${digits.substring(0, 3)}) ${digits.substring(3, 6)}-${digits.substring(6, 8)}-${digits.substring(8, 10)}"
            else -> raw.orEmpty()
        }
    }

    fun payloadList(json: JSONObject?): JSONArray = when {
        json == null -> JSONArray()
        json.optJSONArray("payload") != null -> json.optJSONArray("payload")!!
        json.optJSONArray("items") != null -> json.optJSONArray("items")!!
        json.optJSONArray("data") != null -> json.optJSONArray("data")!!
        json.optJSONArray("lessons") != null -> json.optJSONArray("lessons")!!
        json.optJSONArray("activities") != null -> json.optJSONArray("activities")!!
        else -> JSONArray()
    }

    // ------------------------------------------------------------ нормализация --

    fun normalizeChild(child: JSONObject): JSONObject {
        val last = asString(firstDefined(child.opt("last_name"), child.opt("lastName")))
        val first = asString(firstDefined(child.opt("first_name"), child.opt("firstName")))
        val middle = asString(firstDefined(child.opt("middle_name"), child.opt("middleName")))
        val name = personName(last, first, middle).ifBlank { asString(firstDefined(child.opt("name"), Words.Student.text)) }
        val school = child.optJSONObject("school")
        val schoolName = asString(
            firstDefined(
                child.opt("school_name"),
                child.opt("schoolName"),
                school?.optString("name"),
                school?.optString("short_name")
            )
        )
        val schoolShort = asString(
            firstDefined(
                school?.optString("short_name"),
                child.opt("school_short_name"),
                schoolName
            )
        )
        return JSONObject()
            .put("id", asString(firstDefined(child.opt("id"), child.opt("user_id"), child.opt("student_id"))))
            .put("personId", asString(firstDefined(child.opt("contingent_guid"), child.opt("person_id"), child.opt("personId"))))
            .put("name", name)
            .put("shortName", first.ifBlank { name })
            .put("classUid", asString(firstDefined(child.opt("class_uid"), child.opt("classUid"))))
            .put("classId", asString(firstDefined(child.opt("class_id"), child.opt("classId"), child.opt("class_unit_id"))))
            .put("className", asString(firstDefined(child.opt("class_name"), child.opt("className"))))
            .put("schoolId", asString(firstDefined(child.opt("school_id"), child.opt("schoolId"), school?.opt("id"))))
            .put("schoolName", schoolName)
            .put("schoolShort", schoolShort)
            .put("globalSchoolId", asString(school?.opt("global_school_id")))
            .put("email", asString(child.opt("email")))
            .put("phone", asString(firstDefined(child.opt("phone"), child.opt("mobile_phone"))))
            .put("avatarUrl", asString(firstDefined(child.opt("avatar_url"), child.opt("avatarUrl"))))
    }

    /** Разбор ответа /api/family/web/v1/profile. */
    fun normalizeProfile(json: JSONObject): JSONObject {
        val profile = json.optJSONObject("profile") ?: JSONObject()
        val childrenArray = json.optJSONArray("children") ?: JSONArray()
        val children = JSONArray()
        for (i in 0 until childrenArray.length()) {
            childrenArray.optJSONObject(i)?.let { children.put(normalizeChild(it)) }
        }
        // Родитель лежит в ответе /api/family/web/v1/profile под
        // children[].representatives[]. Ключ "profile" в ответе МЭШ — это сам
        // ученик, поэтому он используется только как запасной вариант.
        val representative = childrenArray.optJSONObject(0)
            ?.optJSONArray("representatives")
            ?.optJSONObject(0)
            ?: profile
        val repFirst = asString(representative.opt("first_name"))
        val repMiddle = asString(representative.opt("middle_name"))
        val parent = JSONObject()
            .put(
                "id",
                asString(
                    firstDefined(
                        representative.opt("person_id"),
                        representative.opt("id"),
                        representative.opt("user_id")
                    )
                )
            )
            .put(
                "name",
                personName(
                    asString(representative.opt("last_name")),
                    repFirst,
                    if (repMiddle.isNotBlank() && repFirst.contains(repMiddle, ignoreCase = true)) "" else repMiddle
                ).ifBlank { Words.Parent.text }
            )
            .put("type", asString(representative.opt("type")))
            .put("email", asString(representative.opt("email")))
            .put("phone", asString(firstDefined(representative.opt("phone"), representative.opt("mobile_phone"))))
        return JSONObject()
            .put("parent", parent)
            .put("children", children)
            .put("defaultChild", if (children.length() > 0) children.optJSONObject(0) else JSONObject.NULL)
            .put("hash", asString(json.opt("hash")))
    }

    /** Предмет + рейтинг ученика по нему. */
    fun normalizeSubject(subject: JSONObject): JSONObject {
        val rank = subject.optJSONObject("rank") ?: JSONObject()
        return JSONObject()
            .put("id", asString(firstDefined(subject.opt("subjectId"), subject.opt("subject_id"), subject.opt("id"))))
            .put("name", asString(firstDefined(subject.opt("subjectName"), subject.opt("subject_name"), subject.opt("name"), Words.Subject.text)))
            .put("average", asNullableDouble(firstDefined(rank.opt("averageMarkFive"), subject.opt("averageMarkFive"))) ?: JSONObject.NULL)
            .put("average30", asNullableDouble(firstDefined(rank.opt("averageMarkFive30"), subject.opt("averageMarkFive30"))) ?: JSONObject.NULL)
            .put("place", asNullableInt(firstDefined(rank.opt("rankPlace"), rank.opt("place"))) ?: JSONObject.NULL)
            .put("place30", asNullableInt(firstDefined(rank.opt("rankPlace30"), rank.opt("place30"))) ?: JSONObject.NULL)
            .put("status", asString(rank.opt("rankStatus")))
            .put("status30", asString(rank.opt("rankStatus30")))
            .put("trend", asString(rank.opt("trend")))
            .put("trend30", asString(rank.opt("trend30")))
            .put("isExam", asBool(firstDefined(subject.opt("isExam"), subject.opt("is_exam"))))
    }

    /**
     * Таблица рейтинга класса: имена, место, «это я», дельты.
     */
    fun buildRankTable(
        members: JSONArray,
        names: Map<String, String>,
        meId: String?,
        monthly: Boolean = false
    ): JSONArray {
        val rows = mutableListOf<JSONObject>()
        for (i in 0 until members.length()) {
            val member = members.optJSONObject(i) ?: continue
            val rank = member.optJSONObject("rank") ?: JSONObject()
            val previous = member.optJSONObject("previousRank") ?: member.optJSONObject("previous_rank") ?: JSONObject()
            val personId = asString(firstDefined(member.opt("personId"), member.opt("person_id")))

            // В режиме «Месяц» МЭШ отдаёт те же показатели с суффиксом 30:
            // averageMarkFive30 / rankPlace30 / rankStatus30 / trend30.
            val average = if (monthly) {
                asNullableDouble(
                    firstDefined(
                        rank.opt("averageMarkFive30"),
                        rank.opt("averageMarkFive"),
                        rank.opt("average_mark"),
                        member.opt("averageMarkFive")
                    )
                )
            } else {
                asNullableDouble(
                    firstDefined(rank.opt("averageMarkFive"), rank.opt("average_mark"), member.opt("averageMarkFive"))
                )
            }
            val previousAverage = if (monthly) {
                asNullableDouble(
                    firstDefined(
                        previous.opt("averageMarkFive30"),
                        previous.opt("averageMarkFive"),
                        previous.opt("average_mark")
                    )
                )
            } else {
                asNullableDouble(firstDefined(previous.opt("averageMarkFive"), previous.opt("average_mark")))
            }
            val place = if (monthly) {
                asNullableInt(firstDefined(rank.opt("rankPlace30"), rank.opt("rankPlace"), rank.opt("place")))
                    ?: (i + 1)
            } else {
                asNullableInt(firstDefined(rank.opt("rankPlace"), rank.opt("place"))) ?: (i + 1)
            }
            val previousPlace = if (monthly) {
                asNullableInt(
                    firstDefined(previous.opt("rankPlace30"), previous.opt("rankPlace"), previous.opt("place"))
                )
            } else {
                asNullableInt(firstDefined(previous.opt("rankPlace"), previous.opt("place")))
            }
            val status = if (monthly) {
                asString(firstDefined(rank.opt("rankStatus30"), rank.opt("rankStatus")))
            } else {
                asString(rank.opt("rankStatus"))
            }
            val trendName = if (monthly) {
                asString(firstDefined(rank.opt("trend30"), rank.opt("trend")))
            } else {
                asString(rank.opt("trend"))
            }

            val placeDelta = if (previousPlace == null) null else previousPlace - place
            val averageDelta = if (average == null || previousAverage == null) null else round(average - previousAverage, 2)
            val trend = when {
                placeDelta != null -> if (placeDelta > 0) 1 else if (placeDelta < 0) -1 else 0
                else -> trendDirection(average, previousAverage)
            }
            rows.add(
                JSONObject()
                    .put("index", i)
                    .put("personId", personId)
                    .put("imageId", asString(firstDefined(member.opt("imageId"), member.opt("image_id"))))
                    .put("place", place)
                    .put("average", average ?: JSONObject.NULL)
                    .put("status", status)
                    .put("trend", trendName)
                    .put("previousPlace", previousPlace ?: JSONObject.NULL)
                    .put("previousAverage", previousAverage ?: JSONObject.NULL)
                    .put("placeDelta", placeDelta ?: JSONObject.NULL)
                    .put("averageDelta", averageDelta ?: JSONObject.NULL)
                    .put("name", names[personId] ?: Words.Unnamed.text)
                    .put("isMe", !meId.isNullOrBlank() && personId == meId)
                    .put("color", gradeColor(average))
                    .put("trendDirection", trend)
                    .put("rankLabel", "#$place")
            )
        }
        val sorted = rows.sortedWith(compareBy({ it.optInt("place", Int.MAX_VALUE) }, { -(it.optDouble("average", 0.0)) }))
        return JSONArray(sorted)
    }

    /** Сводка по рейтингу класса — KPI-плитки на вкладке «Рейтинг». */
    fun summarizeRank(rows: JSONArray, meId: String?): JSONObject {
        val list = (0 until rows.length()).mapNotNull { rows.optJSONObject(it) }
        val averages = list.mapNotNull { asNullableDouble(it.opt("average")) }
        val me = list.firstOrNull { it.optBoolean("isMe") }
        val leader = list.firstOrNull()
        val summary = JSONObject()
        val classAverage = round(mean(averages), 2)

        summary.put("total", list.size)
        summary.put("withMarks", averages.size)
        summary.put("classAverage", classAverage ?: JSONObject.NULL)
        summary.put("classMedian", round(median(averages), 2) ?: JSONObject.NULL)
        summary.put("classMin", averages.minOrNull() ?: JSONObject.NULL)
        summary.put("classMax", averages.maxOrNull() ?: JSONObject.NULL)

        val myAverage = me?.let { asNullableDouble(it.opt("average")) }
        val myPlace = me?.let { asNullableInt(it.opt("place")) }
        summary.put("myAverage", myAverage ?: JSONObject.NULL)
        summary.put("myPlace", myPlace ?: JSONObject.NULL)
        summary.put("myRow", me ?: JSONObject.NULL)
        summary.put("myTrend", me?.optInt("trendDirection") ?: 0)
        summary.put("myDelta", me?.opt("averageDelta") ?: JSONObject.NULL)

        val leaderAverage = leader?.let { asNullableDouble(it.opt("average")) }
        summary.put(
            "leader",
            if (leader == null) JSONObject.NULL else JSONObject()
                .put("name", leader.optString("name"))
                .put("average", leaderAverage ?: JSONObject.NULL)
                .put("personId", leader.optString("personId"))
        )
        summary.put(
            "gapToLeader",
            if (myAverage == null || leaderAverage == null) JSONObject.NULL else round(leaderAverage - myAverage, 2) ?: JSONObject.NULL
        )

        // «сосед сверху» — ближайшее место выше моего
        val above = if (myPlace == null) emptyList() else list.filter { asNullableInt(it.opt("place")) ?: 0 < myPlace }
        val next = above.maxByOrNull { asNullableInt(it.opt("place")) ?: 0 }
        val nextAverage = next?.let { asNullableDouble(it.opt("average")) }
        summary.put(
            "gapToNext",
            if (myAverage == null || nextAverage == null) JSONObject.NULL else round(nextAverage - myAverage, 2) ?: JSONObject.NULL
        )
        summary.put("aheadOfMe", if (myPlace == null) JSONObject.NULL else list.count { (asNullableInt(it.opt("place")) ?: 0) < myPlace })
        summary.put("behindMe", if (myPlace == null) JSONObject.NULL else list.count { (asNullableInt(it.opt("place")) ?: 0) > myPlace })
        summary.put("aboveClassAverage", if (myAverage == null || classAverage == null) JSONObject.NULL else myAverage >= classAverage)

        val places = list.mapNotNull { asNullableInt(it.opt("place")) }
        summary.put("bestPlace", places.minOrNull() ?: JSONObject.NULL)
        summary.put("worstPlace", places.maxOrNull() ?: JSONObject.NULL)
        summary.put("histogram", histogram(averages))
        return summary
    }

    fun normalizeMark(mark: JSONObject): JSONObject {
        val text = asString(firstDefined(mark.opt("value"), mark.opt("mark"))).trim()
        val rawDate = asString(firstDefined(mark.opt("date"), mark.opt("created_at")))
        val point = markPoint(text, asBool(mark.opt("is_point")), asString(mark.opt("point_date")), rawDate, today())
        return JSONObject()
        .put("id", asString(firstDefined(mark.opt("id"), mark.opt("mark_id"))))
        .put("value", point.grade ?: JSONObject.NULL)
        .put("markText", text)
        .put("pointDeadline", point.deadline ?: JSONObject.NULL)
        .put("subjectId", asString(firstDefined(mark.opt("subject_id"), mark.opt("subjectId"))))
        .put("subjectName", asString(firstDefined(mark.opt("subject_name"), mark.opt("subjectName"), "—")))
        .put("controlForm", asString(firstDefined(mark.opt("control_form_name"), mark.opt("controlForm"), "—")))
        .put("weight", asNullableDouble(mark.opt("weight")) ?: 1.0)
        .put("date", rawDate.takeIf { it.isNotBlank() }?.let(::toIso).orEmpty())
        .put("comment", asString(mark.opt("comment")))
        .put("isExam", asBool(firstDefined(mark.opt("is_exam"), mark.opt("isExam"))))
        .put("hasFiles", asBool(mark.opt("has_files")))
    }

    /**
     * Нормализует ответ `/api/family/web/v1/subject_marks`.
     *
     * Реальный МЭШ отдаёт по предмету: `subject_id`, `subject_name`, `average`,
     * `average_by_all`, `year_mark`, `dynamic` и `periods[]`, внутри которых
     * лежат четвертные оценки и список оценок `marks[]`.
     */
    fun normalizeSubjectMarks(items: JSONArray, details: JSONArray = JSONArray()): JSONArray {
        val result = JSONArray()
        fun objects(array: JSONArray?) = (0 until (array?.length() ?: 0)).mapNotNull { array?.optJSONObject(it) }
        fun id(raw: JSONObject) = asString(firstDefined(raw.opt("id"), raw.opt("mark_id")))
        fun subjectId(raw: JSONObject) = asString(firstDefined(raw.opt("subject_id"), raw.opt("subjectId")))
        fun subjectName(raw: JSONObject) = asString(firstDefined(raw.opt("subject_name"), raw.opt("subjectName")))
        val schoolYear = schoolYearStart(today()).take(4).toInt()
        val detailed = objects(details)
        val byId = detailed.filter { id(it).isNotBlank() }.associateBy(::id)
        val summaries = objects(items).toMutableList()
        val knownIds = summaries.map(::subjectId).filter(String::isNotBlank).toMutableSet()
        val knownNames = summaries.map(::subjectName).toMutableSet()
        val namesWithoutId = summaries.filter { subjectId(it).isBlank() }.map(::subjectName).toSet()
        for (raw in detailed) {
            val sid = subjectId(raw)
            val name = subjectName(raw)
            if (sid.isNotBlank() && sid !in knownIds && name !in namesWithoutId ||
                sid.isBlank() && name.isNotBlank() && name !in knownNames) {
                summaries.add(JSONObject().put("subject_id", sid).put("subject_name", name))
                knownIds.add(sid)
                knownNames.add(name)
            }
        }
        val bySubjectId = detailed.groupBy(::subjectId)
        val bySubjectName = detailed.groupBy(::subjectName)
        val nameCounts = summaries.groupingBy(::subjectName).eachCount()
        for (item in summaries) {
            val name = subjectName(item).ifBlank { "—" }
            val sid = subjectId(item).ifBlank {
                if (nameCounts[name] == 1) bySubjectName[name].orEmpty().map(::subjectId).filter(String::isNotBlank).distinct().singleOrNull().orEmpty() else ""
            }
            fun normalize(raw: JSONObject): JSONObject {
                val detail = byId[id(raw)]?.takeIf { subjectId(it).let { detailedId -> detailedId.isBlank() || sid.isBlank() || detailedId == sid } }
                val source = if (detail == null || detail === raw) raw else {
                    val merged = JSONObject()
                    for (piece in listOf(raw, detail)) for (key in piece.keys()) {
                        val value = piece.opt(key)
                        if (firstDefined(value) != null) merged.put(key, value)
                    }
                    merged
                }
                return normalizeMark(source).put("subjectId", sid).put("subjectName", name)
            }
            val subjectDetails = if (sid.isBlank()) bySubjectName[name].orEmpty().filter { subjectId(it).isBlank() } else
                bySubjectId[sid].orEmpty() + bySubjectName[name].orEmpty().filter {
                    subjectId(it).isBlank() && nameCounts[name] == 1
                }
            val rawTop = item.optJSONArray("marks")
            val top = objects(rawTop).map(::normalize)
            val detailedMarks = subjectDetails.map(::normalize)
            val periods = JSONArray()
            val nested = mutableListOf<JSONObject>()
            val rawPeriods = objects(item.optJSONArray("periods")).ifEmpty {
                // Older responses keep the current period's metadata in the subject itself.
                if (asString(item.opt("period")).isBlank()) emptyList() else listOf(item)
            }
            for (period in rawPeriods) {
                val rows = objects(period.optJSONArray("marks")).map(::normalize)
                nested.addAll(rows)
                val shortForm = period === item
                val reported = asNullableDouble(if (shortForm) item.opt("average") else period.opt("value"))
                    ?.takeIf { it in 1.0..5.0 }
                periods.put(JSONObject()
                    .put("title", asString(if (shortForm) item.opt("period") else period.opt("title")))
                    .put("start", diaryPeriodDay(asString(firstDefined(period.opt("start_iso"), period.opt("start"))), schoolYear).orEmpty())
                    .put("end", diaryPeriodDay(asString(firstDefined(period.opt("end_iso"), period.opt("end"))), schoolYear).orEmpty())
                    .put("value", reported ?: asNullableDouble(period.opt("fixed_value")) ?: JSONObject.NULL)
                    .put("reportedAverage", reported ?: JSONObject.NULL)
                    .put("fixedMark", asString(period.opt("fixed_value")))
                    .put("dynamic", asString(period.opt("dynamic")))
                    .put("count", rows.size)
                    .put("marks", JSONArray(rows)))
            }
            val allMarks = mergeMarkSources(mergeMarkSources(nested, top), detailedMarks)
            val sortedMarks = if (allMarks.isNotEmpty()) allMarks.sortedByDescending { it.optString("date") } else {
                // Numeric-only summaries have no server mark ID or date for a detail request.
                (0 until (rawTop?.length() ?: 0)).mapNotNull { index ->
                    val raw = rawTop?.opt(index)
                    val value = asNullableDouble(raw) ?: return@mapNotNull null
                    normalizeMark(JSONObject().put("value", value)).put("subjectId", sid).put("subjectName", name)
                }
            }
            result.put(
                JSONObject()
                    .put("subjectId", sid)
                    .put("subjectName", name)
                    .put("average", asNullableDouble(item.opt("average")) ?: JSONObject.NULL)
                    .put("averageByAll", asNullableDouble(item.opt("average_by_all")) ?: JSONObject.NULL)
                    .put(
                        "yearMark",
                        asNullableDouble(
                            firstDefined(
                                item.opt("year_mark"),
                                item.opt("yearMark"),
                                item.opt("final_mark")
                            )
                        ) ?: JSONObject.NULL
                    )
                    .put("fixedMark", asString(item.opt("fixed_value")))
                    .put("yearMarkText", asString(firstDefined(item.opt("year_mark"), item.opt("yearMark"), item.opt("final_mark"))))
                    .put("dynamic", asString(item.opt("dynamic")))
                    .put("periods", periods)
                    .put("marks", JSONArray(sortedMarks))
            )
        }
        return result
    }

    /**
     * Нормализует список учебных годов из `/api/ej/core/family/v1/academic_years`.
     *
     * МЭШ отдаёт массив `[{id, name, begin_date, end_date, calendar_id, current_year}]`,
     * где `id` — это и есть `academic_year_id`. Идентификаторы и названия годов
     * НЕ хардкодятся: всё берётся из ответа API и кэшируется клиентом.
     */
    fun normalizeAcademicYears(items: JSONArray): JSONArray {
        val result = mutableListOf<JSONObject>()
        for (index in 0 until items.length()) {
            val item = items.optJSONObject(index) ?: continue
            val id = asString(item.opt("id"))
            if (id.isBlank()) continue
            result.add(
                JSONObject()
                    .put("id", id)
                    .put("name", asString(firstDefined(item.opt("name"), id)))
                    .put("beginDate", toIso(asString(item.opt("begin_date"))))
                    .put("endDate", toIso(asString(item.opt("end_date"))))
                    .put("currentYear", asBool(item.opt("current_year")))
            )
        }
        return JSONArray(result.sortedBy { it.optString("beginDate") })
    }

    /**
     * Нормализует ответ `/api/family/web/v1/final_marks/v2`.
     *
     * В ответе `subjects[]`: `id`, `name`, `year_mark`, `intermediate_attestation_mark`,
     * `training_camp_mark` и `periods[]` (четверти/триместры с `final_mark`).
     */
    fun normalizeFinalMarks(json: JSONObject?): JSONArray {
        val subjects = json?.optJSONArray("subjects") ?: JSONArray()
        val result = JSONArray()
        for (index in 0 until subjects.length()) {
            val subject = subjects.optJSONObject(index) ?: continue
            val periods = JSONArray()
            val rawPeriods = subject.optJSONArray("periods") ?: JSONArray()
            for (p in 0 until rawPeriods.length()) {
                val period = rawPeriods.optJSONObject(p) ?: continue
                val rawValue = firstDefined(period.opt("final_mark"), period.opt("value"))
                val value = asNullableDouble(rawValue)
                periods.put(
                    JSONObject()
                        .put("id", asString(period.opt("id")))
                        .put("name", asString(firstDefined(period.opt("name"), Words.Period.text)))
                        .put("ordinal", asString(period.opt("ordinal")))
                        .put("value", value ?: JSONObject.NULL)
                        .put("markText", asString(rawValue))
                        .put("start", asString(period.opt("start_date")))
                        .put("end", asString(period.opt("end_date")))
                )
            }
            result.put(
                JSONObject()
                    .put("subjectId", asString(subject.opt("id")))
                    .put("subjectName", asString(firstDefined(subject.opt("name"), "—")))
                    .put("yearMark", asNullableDouble(subject.opt("year_mark")) ?: JSONObject.NULL)
                    .put("yearMarkText", asString(subject.opt("year_mark")))
                    .put(
                        "attestationMark",
                        asNullableDouble(subject.opt("intermediate_attestation_mark")) ?: JSONObject.NULL
                    )
                    .put("campMark", asNullableDouble(subject.opt("training_camp_mark")) ?: JSONObject.NULL)
                    .put("periods", periods)
            )
        }
        return result
    }

    /** Приводит относительную ссылку МЭШ к абсолютному URL. */
    fun absoluteUrl(raw: String?): String {
        val text = raw?.trim().orEmpty()
        if (text.isBlank()) return ""
        if (text.startsWith("//")) return "https:$text"
        if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(text)) return text
        return HOST + if (text.startsWith("/")) text else "/$text"
    }

    private fun collectMaterialUrls(value: Any?, out: MutableSet<String>, depth: Int = 0) {
        if (value == null || value == JSONObject.NULL || depth > 5) return
        when (value) {
            is String -> absoluteUrl(value).takeIf { it.isNotBlank() }?.let(out::add)
            is JSONArray -> for (i in 0 until value.length()) {
                collectMaterialUrls(value.opt(i), out, depth + 1)
            }
            is JSONObject -> {
                listOf(
                    "url", "link", "href", "address",
                    "web_url", "webUrl", "action_url", "actionUrl",
                    "target_url", "targetUrl", "resource_url", "resourceUrl"
                ).forEach { key ->
                    if (value.has(key)) collectMaterialUrls(value.opt(key), out, depth + 1)
                }
                // Ссылки иногда лежат во вложенных объектах action/target/resource.
                listOf("urls", "action", "target", "resource").forEach { key ->
                    if (value.has(key)) collectMaterialUrls(value.opt(key), out, depth + 1)
                }
            }
            else -> Unit
        }
    }

    private fun materialUrls(material: JSONObject): List<String> {
        val out = linkedSetOf<String>()
        collectMaterialUrls(material, out)
        return out.toList()
    }

    fun normalizeHomework(item: JSONObject): JSONObject {
        val due = asString(
            firstDefined(
                item.opt("date_prepared_for"),
                item.opt("date_prepared"),
                item.opt("deadline"),
                item.opt("due_date")
            )
        )
        val assigned = asString(
            firstDefined(item.opt("date_assigned_on"), item.opt("date_assigned"), item.opt("date"))
        )
        val rawMaterials = item.optJSONArray("materials") ?: JSONArray()
        val materials = JSONArray()
        val attachments = JSONArray()
        for (i in 0 until rawMaterials.length()) {
            val material = rawMaterials.optJSONObject(i) ?: continue
            val type = material.optString("type")
            val title = asString(firstDefined(material.opt("title"), material.opt("name")))
            val urls = materialUrls(material)
            val isCdz = MeshCdz.isCdz(material)
            materials.put(
                JSONObject()
                    .put("type", type)
                    .put("typeName", MeshCdz.typeLabel(type, material.optString("type_name")))
                    .put("title", title)
                    .put("description", asString(material.opt("description")))
                    .put("partnerName", asString((material.optJSONObject("partner") ?: material.optJSONObject("publishing_house"))?.opt("name")))
                    .put("actionId", material.optInt("action_id"))
                    .put("actionName", material.optString("action_name"))
                    .put("uuid", material.optString("uuid"))
                    .put("atomicId", asString(material.opt("atomic_id")))
                    .put("materialId", asString(firstDefined(material.opt("uuid"), material.opt("id"))))
                    .put("selectedMode", material.optString("selected_mode"))
                    .put("isCdz", isCdz)
                    // Дневник открывает только результат попытки, полученный отдельно из LRS.
                    .put("url", if (isCdz) "" else urls.firstOrNull().orEmpty())
                    .put("urls", JSONArray(urls))
            )
            // Файлы МЭШ приходят внутри materials с type=attachments.
            if (type.lowercase(Locale.US) in setOf("attachment", "attachments", "file", "files")) {
                urls.forEachIndexed { index, url ->
                    attachments.put(
                        JSONObject()
                            .put("name", if (urls.size > 1) "$title ${index + 1}" else title)
                            .put("url", url)
                    )
                }
            }
        }
        // На случай старого формата, где файлы лежат в item.attachments.
        val rawAttachments = item.optJSONArray("attachments") ?: JSONArray()
        for (i in 0 until rawAttachments.length()) {
            val attachment = rawAttachments.optJSONObject(i) ?: continue
            attachments.put(
                JSONObject()
                    .put("name", asString(firstDefined(attachment.opt("name"), attachment.opt("file_name"))))
                    .put(
                        "url",
                        absoluteUrl(
                            asString(
                                firstDefined(
                                    attachment.opt("url"),
                                    attachment.opt("link"),
                                    attachment.opt("href"),
                                    attachment.optJSONObject("url")?.optString("url")
                                )
                            )
                        )
                    )
            )
        }
        val homeworkId = asString(
            firstDefined(
                item.opt("homework_entry_student_id"),
                item.opt("homework_id"),
                item.opt("homeworkId"),
                item.opt("id")
            )
        )
        return JSONObject()
            .put("id", homeworkId)
            .put("homeworkId", homeworkId)
            .put("homeworkEntryId", asString(item.opt("homework_entry_id")))
            // `homework_entry_student_id` — именно его МЭШ ждёт в URL отметки «выполнено».
            .put(
                "entryStudentId",
                asString(firstDefined(item.opt("homework_entry_student_id"), item.opt("homeworkEntryStudentId")))
            )
            // Тип задания (oo/dz/…) — в отметке уходит в query в верхнем регистре.
            .put("entryType", asString(firstDefined(item.opt("type"), "oo")).uppercase(Locale.US))
            .put("subjectId", asString(firstDefined(item.opt("subject_id"), item.opt("subjectId"))))
            .put("subjectName", asString(firstDefined(item.opt("subject_name"), item.opt("subjectName"), "—")))
            .put("description", asString(firstDefined(item.opt("description"), item.opt("homework"), item.opt("text"))))
            .put("assignedOn", if (assigned.isBlank()) JSONObject.NULL else toIso(assigned))
            .put("lessonDate", asString(firstDefined(item.opt("date"), item.opt("lesson_date_time"))).let { if (it.isBlank()) JSONObject.NULL else toIso(it) })
            .put("dueAt", asString(firstDefined(item.opt("deadline"), item.opt("due_date"), due))
                .takeIf { it.length >= 16 && (it[10] == 'T' || it[10] == ' ') } ?: JSONObject.NULL)
            .put("dueDate", if (due.isBlank()) JSONObject.NULL else toIso(due))
            .put("isDone", asBool(firstDefined(item.opt("is_done"), item.opt("isDone"))))
            .put("materials", materials)
            .put("attachments", attachments)
    }

    /** Расписание: собираем только реальные уроки — без перемен и пустых слотов. */
    fun normalizeSchedule(json: JSONObject?, defaultDate: String): JSONArray {
        val lessons = JSONArray()
        val numberRe = Regex("(\\d+)")
        fun push(item: JSONObject?, dayIso: String?) {
            if (item == null) return
            fun text(value: Any?): String = when (value) {
                is String -> value.trim()
                is Number -> asString(value)
                else -> ""
            }
            val lessonObj = item.optJSONObject("lesson")
            val type = item.optString("type").uppercase(Locale.US)
            val begin = asString(
                firstDefined(
                    item.opt("begin_time"), item.opt("start_time"),
                    item.opt("startTime"), item.opt("time_from"), item.opt("time")
                )
            )
            val end = asString(
                firstDefined(
                    item.opt("end_time"), item.opt("finish_time"),
                    item.opt("endTime"), item.opt("time_to")
                )
            )
            val subject = asString(
                firstDefined(
                    lessonObj?.opt("subject_name"), lessonObj?.opt("subjectName"),
                    item.opt("subject_name"), item.opt("subjectName"),
                    item.optJSONObject("subject")?.optString("name")
                )
            )
            val subjectId = asString(
                firstDefined(
                    lessonObj?.opt("subject_id"), lessonObj?.opt("subjectId"),
                    item.opt("subject_id"), item.opt("subjectId"),
                    item.optJSONObject("subject")?.optString("id")
                )
            )
            // МЭШ отдаёт в activities ещё и перемены: type=BREAK, info="Перемена".
            if (type in setOf("BREAK", "WINDOW", "EMPTY", "LUNCH")) return
            if (subject.isBlank() || subject == "—" || subject == "-") return
            if (begin.isBlank() && end.isBlank()) return

            val teacherObj = lessonObj?.optJSONObject("teacher") ?: item.optJSONObject("teacher")
            val teacher = firstDefined(
                teacherObj?.optString("fio"),
                item.opt("teacher_name"), item.opt("teacherName"),
                listOfNotNull(
                    teacherObj?.optString("last_name"),
                    teacherObj?.optString("first_name"),
                    teacherObj?.optString("middle_name")
                ).joinToString(" ").trim().takeIf { it.isNotBlank() }
            )
            val lessonRoom = lessonObj?.optJSONObject("room")
            val itemRoom = item.optJSONObject("room")
                ?: item.optJSONObject("cabinet")
                ?: item.optJSONObject("auditorium")
            val roomNumber = asString(
                firstDefined(
                    text(item.opt("room_number")), text(item.opt("roomNumber")),
                    text(item.opt("cabinet_number")), text(item.opt("cabinetNumber")),
                    text(item.opt("auditorium_number")), text(item.opt("office_number")),
                    text(lessonObj?.opt("room_number")),
                    text(lessonRoom?.opt("number")), text(lessonRoom?.opt("num")),
                    text(itemRoom?.opt("number")), text(itemRoom?.opt("num")),
                    text(itemRoom?.opt("cabinet_number"))
                )
            )
            val roomName = asString(
                firstDefined(
                    text(item.opt("room_name")), text(item.opt("roomName")),
                    text(item.opt("cabinet_name")), text(item.opt("cabinet")),
                    text(item.opt("room")),
                    text(lessonObj?.opt("room_name")), text(lessonObj?.opt("roomName")),
                    text(lessonObj?.opt("room")),
                    text(itemRoom?.opt("name")), text(itemRoom?.opt("title")),
                    text(lessonRoom?.opt("name")), text(lessonRoom?.opt("title"))
                )
            )
            val room = if (roomNumber.isNotBlank()) {
                val clean = roomNumber.trim()
                when {
                    clean.startsWith("каб", true) || clean.contains("зал", true) ||
                        clean.contains("спорт", true) -> clean
                    else -> Words.Room(clean)
                }
            } else {
                roomName
            }
            val mark = firstDefined(
                lessonObj?.opt("mark"),
                item.opt("mark"), item.opt("mark_value"),
                lessonObj?.optJSONArray("marks")?.optJSONObject(0)?.opt("value")
            )
            val rawMarks = firstDefined(
                lessonObj?.optJSONArray("marks"),
                item.optJSONArray("marks")
            ) as? JSONArray ?: JSONArray()
            val normalizedMarks = JSONArray()
            for (i in 0 until rawMarks.length()) {
                rawMarks.optJSONObject(i)?.let { normalizedMarks.put(normalizeMark(it)) }
            }
            if (normalizedMarks.length() == 0 && mark != null) {
                normalizedMarks.put(
                    JSONObject()
                        .put("value", mark)
                        .put("weight", 1.0)
                        .put("markText", asString(mark))
                )
            }
            val homework = asString(
                firstDefined(
                    text(lessonObj?.opt("homework")),
                    text(item.opt("homework")), text(item.opt("home_task")), text(item.opt("description"))
                )
            )
            val homeworkId = asString(
                firstDefined(
                    lessonObj?.opt("homework_entry_student_id"),
                    lessonObj?.opt("homework_entry_id"), lessonObj?.opt("homework_id"),
                    item.opt("homework_entry_student_id"),
                    item.opt("homework_entry_id"), item.opt("homework_id")
                )
            )
            // Логика статуса пропуска повторяет веб-дневник МЭШ:
            // health_status + absence_reason_id задают причину, а
            // nonattendance_reason_id = 6/8 — заявление/без уведомления.
            val isMissed = asBool(
                firstDefined(
                    lessonObj?.opt("is_missed_lesson"), item.opt("is_missed_lesson"),
                    lessonObj?.opt("is_missed"), item.opt("is_missed")
                )
            )
            val absenceReasonId = asNullableInt(
                firstDefined(
                    lessonObj?.opt("absence_reason_id"), item.opt("absence_reason_id")
                )
            )?.takeIf { it != 0 }
            val nonattendanceReasonId = asNullableInt(
                firstDefined(
                    lessonObj?.opt("nonattendance_reason_id"), item.opt("nonattendance_reason_id")
                )
            )
            val healthStatus = asString(
                firstDefined(
                    lessonObj?.opt("health_status"), item.opt("health_status")
                )
            ).lowercase(Locale.US).replace("_", "")
            val attendanceTone = when {
                !isMissed -> ""
                healthStatus == "exempt" && absenceReasonId != null -> "neutral"
                healthStatus == "sick" && absenceReasonId != null -> "cyan"
                healthStatus == "sickwithinfection" && absenceReasonId != null -> "cyan"
                nonattendanceReasonId == 6 -> "neutral"
                nonattendanceReasonId == null || nonattendanceReasonId == 8 -> "red"
                else -> "neutral"
            }
            val number = asNullableInt(
                firstDefined(
                    item.opt("lesson_number"), item.opt("number"),
                    lessonObj?.opt("lesson_number")
                )
            ) ?: numberRe.find(item.optString("info"))?.groupValues?.get(1)?.toIntOrNull()

            lessons.put(
                JSONObject()
                    .put("date", toIso(asString(firstDefined(item.opt("date"), item.opt("day"), dayIso, defaultDate))))
                    .put("number", number ?: JSONObject.NULL)
                    .put("lessonId", asString(firstDefined(lessonObj?.opt("schedule_item_id"), item.opt("schedule_item_id"),
                        lessonObj?.opt("lesson_schedule_item_id"), item.opt("lesson_schedule_item_id"),
                        lessonObj?.opt("lesson_id"), item.opt("lesson_id"), lessonObj?.opt("id"), item.opt("id"))))
                    .put("source", asString(firstDefined(lessonObj?.opt("source"), item.opt("source"), type.takeIf { it == "AE" || it == "EC" }, "PLAN")))
                    .put("begin", if (begin.isBlank()) JSONObject.NULL else begin.take(5))
                    .put("end", if (end.isBlank()) JSONObject.NULL else end.take(5))
                    .put("subjectId", subjectId)
                    .put("subject", subject)
                    .put("teacher", asString(teacher))
                    .put("room", room)
                    .put("building", collegeBuilding(text(lessonObj?.opt("building_name")), text(item.opt("building_name"))))
                    .put("homework", homework)
                    .put("homeworkId", homeworkId)
                    .put("mark", asNullableDouble(mark) ?: JSONObject.NULL)
                    .put("marks", normalizedMarks)
                    .put("attendance", if (isMissed) "Н" else "")
                    .put("attendanceTone", attendanceTone)
                    .put("isCancelled", asBool(firstDefined(lessonObj?.opt("is_cancelled"), item.opt("cancelled"), item.opt("is_cancel"), item.opt("isCancelled"))))
            )
        }

        // activities — родной формат МЭШ (begin_time, lesson.subject_name, lesson.teacher, room_name).
        // Важно: только activities, иначе payloadList() вернёт тот же массив и уроки удвоятся.
        val activities = json?.optJSONArray("activities")
        if (activities != null) {
            for (i in 0 until activities.length()) {
                activities.optJSONObject(i)?.let { push(it, defaultDate) }
            }
        } else {
            val list = payloadList(json)
            for (i in 0 until list.length()) {
                val entry = list.optJSONObject(i) ?: continue
                val dayIso = asString(firstDefined(entry.opt("date"), entry.opt("day"), entry.opt("date_from")))
                val nested = entry.optJSONArray("lessons") ?: entry.optJSONArray("lesson_list") ?: entry.optJSONArray("items")
                if (nested != null) {
                    for (j in 0 until nested.length()) push(nested.optJSONObject(j), dayIso)
                } else {
                    push(entry, dayIso.ifBlank { null })
                }
            }
        }
        val sorted = (0 until lessons.length()).mapNotNull { lessons.optJSONObject(it) }
            .sortedWith(compareBy({ it.optString("date") }, { it.optString("begin") }, { it.optInt("number") }))
        return JSONArray(sorted)
    }

    /** Сводка по оценкам: средняя, взвешенная и по предметам. */
    fun summarizeMarks(marks: List<JSONObject>): JSONObject {
        val values = marks.mapNotNull { asNullableDouble(it.opt("value")) }
        var weightedSum = 0.0
        var weights = 0.0
        marks.forEach { mark ->
            val value = asNullableDouble(mark.opt("value")) ?: return@forEach
            val weight = (asNullableDouble(mark.opt("weight")) ?: 1.0).takeIf { it > 0 } ?: 1.0
            weightedSum += value * weight
            weights += weight
        }
        val bySubject = linkedMapOf<String, MutableList<JSONObject>>()
        marks.forEach { mark ->
            val key = mark.optString("subjectId").ifBlank { mark.optString("subjectName") }
            bySubject.getOrPut(key) { mutableListOf() }.add(mark)
        }
        val subjectList = bySubject.values.map { group ->
            val groupValues = group.mapNotNull { asNullableDouble(it.opt("value")) }
            val average = round(mean(groupValues), 2)
            JSONObject()
                .put("subjectId", group.first().optString("subjectId"))
                .put("subjectName", group.first().optString("subjectName"))
                .put("count", group.size)
                .put("average", average ?: JSONObject.NULL)
                .put("median", round(median(groupValues), 2) ?: JSONObject.NULL)
                .put("color", gradeColor(average))
                .put("marks", JSONArray(group.sortedByDescending { it.optString("date") }))
        }.sortedByDescending { it.optDouble("average", 0.0) }

        // Единицу не показываем — её в школе не ставят.
        val byValue = JSONArray()
        listOf(5, 4, 3, 2).forEach { value ->
            byValue.put(
                JSONObject()
                    .put("value", value)
                    .put("count", values.count { Math.round(it).toInt() == value })
                    .put("color", gradeColor(value.toDouble()))
            )
        }
        val sortedMarks = marks.sortedByDescending { it.optString("date") }
        return JSONObject()
            .put("count", marks.size)
            .put("withValue", values.size)
            .put("average", round(mean(values), 2) ?: JSONObject.NULL)
            .put("weightedAverage", if (weights > 0) round(weightedSum / weights, 2) ?: JSONObject.NULL else JSONObject.NULL)
            .put("median", round(median(values), 2) ?: JSONObject.NULL)
            .put("best", values.maxOrNull() ?: JSONObject.NULL)
            .put("worst", values.minOrNull() ?: JSONObject.NULL)
            .put("bySubject", JSONArray(subjectList))
            .put("byValue", byValue)
            .put("lastMark", sortedMarks.firstOrNull() ?: JSONObject.NULL)
    }

    // -------------------------------------------------------------------- даты ----

    private fun formatter(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun today(): String = formatter().format(Date())

    /**
     * Ключ «учебного дня» для дневного кэша рейтинга: день начинается в 05:00.
     * Первый вход после 05:00 создаёт кэш на весь день; до 05:00 ещё действует
     * кэш предыдущего календарного дня.
     */
    fun academicDayKey(now: Long = System.currentTimeMillis()): String {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now
        calendar.add(Calendar.HOUR_OF_DAY, -5)
        return formatter().format(calendar.time)
    }

    fun toIso(value: String?): String {
        val text = value?.trim() ?: return today()
        val iso = Regex("^(\\d{4})-(\\d{2})-(\\d{2})").find(text)
        if (iso != null) return "${iso.groupValues[1]}-${iso.groupValues[2]}-${iso.groupValues[3]}"
        val ru = Regex("^(\\d{2})\\.(\\d{2})\\.(\\d{4})").find(text)
        if (ru != null) return "${ru.groupValues[3]}-${ru.groupValues[2]}-${ru.groupValues[1]}"
        return today()
    }

    fun parseIso(iso: String): Calendar {
        val calendar = Calendar.getInstance()
        runCatching { calendar.time = formatter().parse(toIso(iso))!! }
        return calendar
    }

    fun addDays(iso: String, days: Int): String {
        val calendar = parseIso(iso)
        calendar.add(Calendar.DAY_OF_YEAR, days)
        return formatter().format(calendar.time)
    }

    /**
     * Дата по умолчанию для экрана ДЗ: обычно завтра, но если сегодня
     * пятница/суббота/воскресенье — ближайший понедельник, чтобы сразу видеть
     * задания на начало учебной недели.
     */
    fun defaultHomeworkDate(today: String = today()): String {
        val weekday = parseIso(today).get(Calendar.DAY_OF_WEEK)
        return when (weekday) {
            Calendar.FRIDAY -> addDays(today, 3)
            Calendar.SATURDAY -> addDays(today, 2)
            Calendar.SUNDAY -> addDays(today, 1)
            else -> addDays(today, 1)
        }
    }

    /**
     * Дата по умолчанию для «Еды и баланса»: в будни — текущий день,
     * в субботу/воскресенье — ближайший учебный понедельник. Иначе экран
     * открывается на выходной, где меню и заказов всё равно нет.
     */
    fun defaultFeedingDate(today: String = today()): String {
        return when (parseIso(today).get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> addDays(today, 2)
            Calendar.SUNDAY -> addDays(today, 1)
            else -> today
        }
    }

    /** Первый день учебного года (1 сентября). */
    fun schoolYearStart(iso: String): String {
        val calendar = parseIso(iso)
        val year = if (calendar.get(Calendar.MONTH) >= Calendar.SEPTEMBER) {
            calendar.get(Calendar.YEAR)
        } else {
            calendar.get(Calendar.YEAR) - 1
        }
        return "$year-09-01"
    }

    private val MONTHS = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    )
    private val WEEKDAYS = listOf("понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье")

    /** "2026-10-12" → "12 октября 2026". */
    fun dateRu(iso: String, weekday: Boolean = false): String {
        if (UiLanguage.code != "ru") {
            val style = if (weekday) java.text.DateFormat.FULL else java.text.DateFormat.LONG
            return java.text.DateFormat.getDateInstance(style, UiLanguage.locale).format(parseIso(iso).time)
        }
        val calendar = parseIso(iso)
        val text = "${calendar.get(Calendar.DAY_OF_MONTH)} ${MONTHS[calendar.get(Calendar.MONTH)]} ${calendar.get(Calendar.YEAR)}"
        if (!weekday) return text
        val index = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7 // понедельник = 0
        return "${WEEKDAYS[index]}, $text"
    }

    /** "2026-10-12" → "12.10.2026". */
    fun dateShort(iso: String?): String {
        if (iso.isNullOrBlank()) return "—"
        if (UiLanguage.code != "ru") {
            return java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT, UiLanguage.locale).format(parseIso(iso).time)
        }
        val normalized = toIso(iso)
        return "${normalized.substring(8, 10)}.${normalized.substring(5, 7)}.${normalized.substring(0, 4)}"
    }

    fun dateRangeText(from: String, to: String): String = "${dateShort(from)} — ${dateShort(to)}"

    // ----------------------------------------------------------------- ЕДА ----

    /**
     * Порядок приёмов пищи, которые показывает раздел «Еда»: завтрак, обед,
     * полдник. Остальные коды (`kind`) в меню столовой не используются.
     */
    val foodMealKinds: List<Int> = listOf(0, 2, 3)

    /**
     * `paymentTypes` комплекса: `1` — только платное, `0` — льготное
     * (бесплатное) питание. Комплекс с `[0, 1]` доступен в обоих режимах.
     */
    fun foodPaymentKinds(types: JSONArray?): Pair<Boolean, Boolean> {
        if (types == null || types.length() == 0) return true to false
        var paid = false
        var free = false
        for (i in 0 until types.length()) {
            when (types.optInt(i)) {
                0 -> free = true
                1 -> paid = true
            }
        }
        return paid to free
    }

    /** Приём пищи по коду `kind` из меню. */
    fun foodKindLabel(kind: Int): String = when (kind) {
        0 -> Words.Breakfast.text
        1 -> Words.MorningSnack.text
        2 -> Words.Lunch.text
        3 -> Words.AfternoonSnack.text
        4 -> Words.Dinner.text
        else -> Words.Meal.text
    }

    /** Копейки → «193,58 ₽». */
    fun formatMoney(kopecks: Long): String {
        if (UiLanguage.code != "ru") {
            return java.text.NumberFormat.getCurrencyInstance(UiLanguage.locale).apply {
                currency = java.util.Currency.getInstance("RUB")
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }.format(java.math.BigDecimal.valueOf(kopecks, 2))
        }
        val sign = if (kopecks < 0) "-" else ""
        val abs = kotlin.math.abs(kopecks)
        return String.format(Locale.US, "%s%d,%02d ₽", sign, abs / 100, abs % 100)
    }

    /** Разбор `allowed-food-state`: флаги, адреса столовой и неделя питания. */
    fun normalizeFoodState(json: JSONObject?): JSONObject {
        val src = json ?: JSONObject()
        val addresses = JSONArray()
        src.optJSONArray("addresses")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val address = item.optJSONObject("address") ?: JSONObject()
                val settings = item.optJSONObject("settings") ?: JSONObject()
                addresses.put(
                    JSONObject()
                        .put("id", address.opt("id") ?: JSONObject.NULL)
                        .put("organizationName", address.optString("organizationName"))
                        .put("text", address.optString("text"))
                        .put("foodboxAvailable", settings.optBoolean("foodboxAvailable", false))
                        .put("preorderAvailable", settings.optBoolean("preorderAvailable", false))
                )
            }
        }
        return JSONObject()
            .put("discountedMeals", src.optBoolean("discountedMeals", false))
            .put("preorderAllowed", src.optBoolean("preorderAllowed", false))
            .put("foodboxAllowed", src.optBoolean("foodboxAllowed", false))
            .put("specialDietComplex", src.optBoolean("specialDietComplex", false))
            .put("addresses", addresses)
            .put("feedingWeek", src.optJSONObject("feedingWeek") ?: JSONObject())
    }

    /** Разбор баланса: `[{contractId, balance, ...}]` → нормализованный список. */
    fun normalizeFoodBalance(items: JSONArray): JSONArray {
        val result = JSONArray()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val constraints = item.optJSONObject("expenseConstraints") ?: JSONObject()
            result.put(
                JSONObject()
                    .put("contractId", item.opt("contractId") ?: JSONObject.NULL)
                    .put("balance", item.optLong("balance", 0L))
                    .put(
                        "expenseDayLimit",
                        constraints.opt("expenseDayLimit") ?: item.opt("expenseDayLimit") ?: JSONObject.NULL
                    )
                    .put(
                        "balanceThreshold",
                        constraints.opt("balanceThreshold") ?: item.opt("balanceThreshold") ?: JSONObject.NULL
                    )
            )
        }
        return result
    }

    /**
     * Разбор меню комплексных обедов: `[{onDate, items:[...], address}]` →
     * `[{date, address, complexes:[{... dishes:[...]}]}]`.
     */
    fun normalizeFoodMenu(items: JSONArray): JSONArray {
        val days = JSONArray()
        for (i in 0 until items.length()) {
            val day = items.optJSONObject(i) ?: continue
            val complexes = JSONArray()
            day.optJSONArray("items")?.let { list ->
                for (j in 0 until list.length()) {
                    val complex = list.optJSONObject(j) ?: continue
                    val dishes = JSONArray()
                    complex.optJSONArray("complexItems")?.let { dishList ->
                        for (k in 0 until dishList.length()) {
                            val dish = dishList.optJSONObject(k)?.optJSONObject("dish") ?: continue
                            dishes.put(
                                JSONObject()
                                    .put("id", dish.opt("id") ?: JSONObject.NULL)
                                    .put("name", dish.optString("name"))
                                    .put("weight", dish.optString("weight"))
                                    .put("calories", dish.optInt("calories", 0))
                                    .put("protein", dish.optDouble("protein", 0.0))
                                    .put("fat", dish.optDouble("fat", 0.0))
                                    .put("carbohydrates", dish.optDouble("carbohydrates", 0.0))
                                    .put("categoryName", dish.optString("categoryName"))
                                    .put("subcategoryName", dish.optString("subcategoryName"))
                                    .put("ingredients", dish.optString("ingredients"))
                            )
                        }
                    }
                    val kind = complex.optInt("kind", -1)
                    val price = complex.optLong("price", 0L)
                    val paymentTypes = JSONArray()
                    complex.optJSONArray("paymentTypes")?.let { types ->
                        for (t in 0 until types.length()) paymentTypes.put(types.optInt(t))
                    }
                    val (paidPayment, freePayment) = foodPaymentKinds(paymentTypes)
                    complexes.put(
                        JSONObject()
                            .put("id", complex.opt("id") ?: JSONObject.NULL)
                            .put("name", complex.optString("name"))
                            .put("kind", kind)
                            .put("kindLabel", foodKindLabel(kind))
                            .put("price", price)
                            .put("priceLabel", formatMoney(price))
                            .put("preorderAllowed", complex.optBoolean("preorderAllowed", false))
                            .put("allowSelectItems", complex.optBoolean("allowSelectItems", false))
                            .put("paymentTypes", paymentTypes)
                            .put("paid", paidPayment)
                            .put("free", freePayment)
                            .put("dishes", dishes)
                    )
                }
            }
            val address = day.optJSONObject("address") ?: JSONObject()
            days.put(
                JSONObject()
                    .put("date", day.optString("onDate"))
                    .put(
                        "address",
                        JSONObject()
                            .put("organizationName", address.optString("organizationName"))
                            .put("text", address.optString("text"))
                    )
                    .put("complexes", complexes)
            )
        }
        return days
    }

    /**
     * Блюда комплекса по убыванию калорийности. Блюда без калорий (`0` или
     * отсутствующее поле) остаются в конце; равные значения сохраняют исходный
     * порядок — сортировка стабильная.
     */
    fun foodDishesByCalories(dishes: JSONArray): JSONArray {
        val sorted = (0 until dishes.length())
            .mapNotNull { dishes.optJSONObject(it) }
            .sortedByDescending { it.optInt("calories", 0) }
        val result = JSONArray()
        sorted.forEach { result.put(it) }
        return result
    }

    /** «Экспресс»-комплексы: в списке приёма пищи они идут после основного блока. */
    fun foodIsExpress(complex: JSONObject): Boolean =
        complex.optString("name").contains("экспресс", ignoreCase = true)

    /**
     * Комплексы выбранного режима оплаты: платные (`paymentTypes` содержит `1`)
     * или льготные (`paymentTypes` содержит `0`). Основной блок приёма пищи идёт
     * первым, «экспрессы» — в конце (порядок внутри групп сохраняется).
     */
    fun foodComplexesFor(all: JSONArray, free: Boolean): JSONArray {
        val kept = mutableListOf<JSONObject>()
        for (i in 0 until all.length()) {
            val complex = all.optJSONObject(i) ?: continue
            val keep = if (free) complex.optBoolean("free", false) else complex.optBoolean("paid", true)
            if (keep) kept.add(complex)
        }
        kept.sortBy { if (foodIsExpress(it)) 1 else 0 }
        val result = JSONArray()
        kept.forEach { result.put(it) }
        return result
    }

    /** Найти день меню по дате (или null, если меню на этот день нет). */
    fun foodDayFor(days: JSONArray?, date: String): JSONObject? {
        if (days == null) return null
        for (i in 0 until days.length()) {
            val day = days.optJSONObject(i) ?: continue
            if (day.optString("date") == date) return day
        }
        return null
    }

    /** Ключ дня недели в `feedingWeek` для даты: monday..sunday. */
    fun feedingWeekKey(iso: String): String {
        val cal = parseIso(iso)
        val idx = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // понедельник = 0
        return listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")[idx]
    }

    /** Доступен ли день для питания согласно `feedingWeek` (если неделя не задана — доступен). */
    fun isFeedingDay(week: JSONObject?, iso: String): Boolean {
        if (week == null || week.length() == 0) return true
        return week.optBoolean(feedingWeekKey(iso), true)
    }

    /** Следующий/предыдущий (`step` = ±1) доступный для питания день, пропуская недоступные. */
    fun nextFeedingDate(startIso: String, week: JSONObject?, step: Int): String {
        var cur = startIso
        repeat(14) {
            cur = addDays(cur, step)
            if (isFeedingDay(week, cur)) return cur
        }
        return cur
    }
}
