package ru.mesh.foss.data

import ru.mesh.foss.core.*

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject

/**
 * Хранилище сессии на Android.
 *
 * Токен МЭШ лежит в EncryptedSharedPreferences (ключ шифрования — в Android Keystore),
 * кэш имён и настройки — в обычных приватных SharedPreferences. Если шифрование
 * недоступно (например, на устройстве без Keystore), используется обычное приватное
 * хранилище приложения с предупреждением в лог.
 */
class SessionStore(
    context: Context,
    /** Префикс файлов аккаунта: пустой — легаси-сессия, иначе `a…`. */
    private val scope: String = "",
) {

    companion object {
        private const val TAG = "MeshSession"
        private const val SESSION_FILE = "mesh_session"
        private const val CACHE_FILE = "mesh_cache"
        private const val SETTINGS_FILE = "mesh_settings"

        private const val KEY_TOKEN = "token"
        private const val KEY_AUTH_COOKIES = "auth_cookies"
        private const val KEY_MOS_ID_SESSION = "mos_id_session"
        private const val KEY_PROFILE_ID = "profileId"
        private const val KEY_STUDENT_ID = "studentId"
        private const val KEY_PERSON_ID = "personId"
        private const val KEY_PARENT_NAME = "parentName"
        private const val KEY_STUDENT_NAME = "studentName"
        private const val KEY_NAMES = "names_v2"
        private const val KEY_RANKING_CACHE = "ranking_cache_v1"
        private const val KEY_MARKS_CACHE = "marks_cache_v1"
        private const val KEY_LAST_REFRESH = "lastRefresh"
        private const val KEY_LAST_UPDATE_CHECK = "lastUpdateCheck"
        private const val KEY_WIDGET_SNAPSHOT = "widget_snapshot_v1"
    }

    private val appContext = context.applicationContext
    private val suffix = if (scope.isBlank()) "" else "_${scope}"
    private var encrypted: Boolean = false
    private val session: SharedPreferences = createSessionPrefs(appContext)
    private val cache: SharedPreferences = appContext.getSharedPreferences(CACHE_FILE + suffix, Context.MODE_PRIVATE)
    internal val localClubs by lazy { LocalClubStore(session) }
    internal val diary by lazy { DiaryPreferences(appContext.getSharedPreferences("diary_preferences" + suffix, Context.MODE_PRIVATE)) }
    private val settings: SharedPreferences = appContext.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE)

    private fun createSessionPrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val prefs = EncryptedSharedPreferences.create(
                context,
                SESSION_FILE + suffix,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
            encrypted = true
            prefs
        } catch (error: Exception) {
            Log.w(TAG, "Шифрованное хранилище недоступно, используется приватное: ${error.message}")
            encrypted = false
            context.getSharedPreferences(SESSION_FILE + suffix, Context.MODE_PRIVATE)
        }
    }

    /** Признак того, что токен защищён ключом устройства. */
    fun isEncrypted(): Boolean = encrypted

    var token: String?
        get() = session.getString(KEY_TOKEN, null)
        set(value) {
            session.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_TOKEN) else putString(KEY_TOKEN, value)
            }.apply()
        }

    /**
     * Cookie jar от QR-входа (Ltpatoken2, session-cookie и т.п.) в JSON.
     * По этим кукам [CookieRefresh] обновляет устаревший токен без повторного
     * QR-входа. Хранится в зашифрованном файле сессии; при выходе стирается.
     */
    var authCookies: String?
        get() = session.getString(KEY_AUTH_COOKIES, null)
        set(value) {
            session.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_AUTH_COOKIES)
                else putString(KEY_AUTH_COOKIES, value)
            }.apply()
        }

    /** `aupd_token` из cookie jar — может быть свежее сохранённого токена. */
    fun cookieAupdToken(): String? =
        CookieJson.parse(authCookies)["aupd_token"]?.takeIf { it.isNotBlank() }

    /**
     * Полное обновление сессии по cookie (OAuth, как refresh.sh).
     * Сохраняет ротированные куки и новый токен в аккаунт.
     */
    fun refreshTokenWithCookies(): String? {
        val jar = CookieJson.parse(authCookies)
        if (jar.isEmpty()) return null
        val refreshed = CookieRefresh.refresh(jar) ?: return null
        authCookies = JSONObject(refreshed.jar as Map<*, *>).toString()
        token = refreshed.token
        return refreshed.token
    }

    /**
     * Сессия id.mos.ru («Моя ID») для карты «Москвёнок» — sessionid из
     * MoskvenokApi.obtainSession. При выходе стирается вместе с куками.
     */
    var mosIdSession: String?
        get() = session.getString(KEY_MOS_ID_SESSION, null)
        set(value) {
            session.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_MOS_ID_SESSION)
                else putString(KEY_MOS_ID_SESSION, value)
            }.apply()
        }

    var profileId: String?
        get() = session.getString(KEY_PROFILE_ID, null)
        set(value) {
            session.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_PROFILE_ID) else putString(KEY_PROFILE_ID, value)
            }.apply()
        }

    var studentId: String?
        get() = session.getString(KEY_STUDENT_ID, null)
        set(value) {
            session.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_STUDENT_ID) else putString(KEY_STUDENT_ID, value)
            }.apply()
        }

    var personId: String?
        get() = session.getString(KEY_PERSON_ID, null)
        set(value) {
            session.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_PERSON_ID) else putString(KEY_PERSON_ID, value)
            }.apply()
        }

    var parentName: String?
        get() = session.getString(KEY_PARENT_NAME, null)
        set(value) {
            session.edit().putString(KEY_PARENT_NAME, value).apply()
        }

    /** Имя активного ученика для виджета и профиля. */
    var studentName: String?
        get() = session.getString(KEY_STUDENT_NAME, null)
        set(value) {
            session.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_STUDENT_NAME) else putString(KEY_STUDENT_NAME, value)
            }.apply()
        }

    var lastRefresh: Long
        get() = session.getLong(KEY_LAST_REFRESH, 0L)
        set(value) {
            session.edit().putLong(KEY_LAST_REFRESH, value).apply()
        }

    /** Время последней попытки проверки обновлений (в миллисекундах). */
    var lastUpdateCheck: Long
        get() = settings.getLong(KEY_LAST_UPDATE_CHECK, 0L)
        set(value) {
            settings.edit().putLong(KEY_LAST_UPDATE_CHECK, value).apply()
        }

    /** Токен + кэш обновляются одной транзакцией — после входа/обновления токена. */
    fun save(
        token: String?,
        profileId: String?,
        studentId: String?,
        personId: String?,
        parentName: String?,
        studentName: String? = null
    ) {
        session.edit().apply {
            if (token != null) putString(KEY_TOKEN, token)
            if (profileId != null) putString(KEY_PROFILE_ID, profileId)
            if (studentId != null) putString(KEY_STUDENT_ID, studentId)
            if (personId != null) putString(KEY_PERSON_ID, personId)
            if (parentName != null) putString(KEY_PARENT_NAME, parentName)
            if (studentName != null) putString(KEY_STUDENT_NAME, studentName)
            putLong(KEY_LAST_REFRESH, System.currentTimeMillis())
        }.apply()
    }

    var markAlertsEnabled: Boolean
        get() = cache.getBoolean("mark_alerts", false)
        set(value) {
            val edit = cache.edit().putBoolean("mark_alerts", value)
            if (!value) cache.all.keys.filter { it.startsWith("seen_marks_") }.forEach { edit.remove(it) }
            edit.apply()
        }

    internal var alertOptions: MarkAlertOptions
        get() = MarkAlertOptions(
            newGrade = cache.getBoolean("alerts_new", true), changed = cache.getBoolean("alerts_changed", true),
            points = cache.getBoolean("alerts_points", true), deadlines = cache.getBoolean("alerts_deadlines", false),
            finals = cache.getBoolean("alerts_finals", false), birthdays = cache.getBoolean("alerts_birthdays", false),
            quiet = cache.getBoolean("alerts_quiet", true), minutes = cache.getInt("alerts_minutes", 30).coerceIn(15, 1440),
            values = cache.getString("alerts_values", "1,2,3,4,5").orEmpty().split(",").mapNotNull(String::toIntOrNull).toSet()
        )
        set(options) {
            cache.edit().putBoolean("alerts_new", options.newGrade).putBoolean("alerts_changed", options.changed)
                .putBoolean("alerts_points", options.points).putBoolean("alerts_deadlines", options.deadlines)
                .putBoolean("alerts_finals", options.finals).putBoolean("alerts_birthdays", options.birthdays)
                .putBoolean("alerts_quiet", options.quiet).putInt("alerts_minutes", options.minutes.coerceIn(15, 1440))
                .putString("alerts_values", options.values.sorted().joinToString(",")).apply()
        }

    fun markHistory(student: String): List<String>? =
        cache.getString("seen_marks_$student", null)?.split(',')?.filter { it.isNotEmpty() }

    fun saveMarkHistory(student: String, fingerprints: List<String>) {
        cache.edit().putString("seen_marks_$student", fingerprints.joinToString(",")).apply()
    }

    val offlineDiary by lazy { OfflineDiary(appContext.cacheDir.resolve("diary" + suffix)) { studentId } }

    fun clearStudentData() {
        diary.clear()
        offlineDiary.clear()
        cache.edit().clear().apply()
        mosIdSession = null
    }

    fun clear() {
        clearStudentData()
        session.edit().clear().apply()
    }

    // --------------------------------------------------------------- виджет --

    /** Небольшой снимок для домашнего виджета Glance. */
    fun saveWidgetSnapshot(json: String) {
        cache.edit().putString(KEY_WIDGET_SNAPSHOT, json).apply()
    }

    fun loadWidgetSnapshot(): JSONObject? {
        val raw = cache.getString(KEY_WIDGET_SNAPSHOT, null) ?: return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    // --------------------------------------------------------------- кэш имён --

    fun loadNameCache(): MutableMap<String, String> {
        val raw = cache.getString(KEY_NAMES, null) ?: return mutableMapOf()
        return try {
            val json = JSONObject(raw)
            val result = mutableMapOf<String, String>()
            json.keys().forEach { key ->
                val name = json.optString(key)
                // Не берём из кэша заглушки: настоящее имя дотянем при следующем запросе.
                if (key.isNotBlank() && name.isNotBlank() && !name.startsWith("Ученик ")) {
                    result[key] = name
                }
            }
            result
        } catch (error: Exception) {
            mutableMapOf()
        }
    }

    @Synchronized
    fun saveName(id: String, name: String) {
        if (id.isBlank() || name.isBlank() || name.startsWith("Ученик ")) return
        val current = loadNameCache().toMutableMap()
        current[id] = name
        cache.edit().putString(KEY_NAMES, JSONObject(current as Map<*, *>).toString()).apply()
    }

    fun saveNameCache(names: Map<String, String>) {
        val json = JSONObject()
        names.forEach { (key, value) -> json.put(key, value) }
        cache.edit().putString(KEY_NAMES, json.toString()).apply()
    }

    // ------------------------------------------------- дневной кэш рейтинга --

    /**
     * Дневной кэш рейтинга. Хранится одним объектом с ключом дня (`day`),
     * списком предметов и таблицами по предметам — так кэш не растёт бесконечно.
     */
    fun loadRankingCache(): JSONObject {
        val raw = cache.getString(KEY_RANKING_CACHE, null) ?: return JSONObject()
        return try {
            JSONObject(raw)
        } catch (error: Exception) {
            JSONObject()
        }
    }

    fun saveRankingCache(value: JSONObject) {
        cache.edit().putString(KEY_RANKING_CACHE, value.toString()).apply()
    }

    // ------------------------------------------- кэш старых оценок (неизменны) --

    /**
     * Старые оценки не меняются, поэтому их можно кэшировать по диапазону дат.
     * Ключ диапазона: "from_to". Возвращает null, если диапазона нет в кэше.
     */
    fun loadMarksRange(from: String, to: String): List<JSONObject>? {
        val raw = cache.getString(KEY_MARKS_CACHE, null) ?: return null
        return try {
            val json = JSONObject(raw)
            val ranges = json.optJSONObject("ranges") ?: return null
            val arr = ranges.optJSONArray("${from}_${to}") ?: return null
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
        } catch (error: Exception) {
            null
        }
    }

    fun saveMarksRange(from: String, to: String, marks: List<JSONObject>) {
        val raw = cache.getString(KEY_MARKS_CACHE, null)
        val json = try {
            JSONObject(raw ?: "{}")
        } catch (error: Exception) {
            JSONObject()
        }
        val ranges = json.optJSONObject("ranges") ?: JSONObject().also { json.put("ranges", it) }
        val arr = JSONArray()
        marks.forEach { arr.put(it) }
        ranges.put("${from}_${to}", arr)
        cache.edit().putString(KEY_MARKS_CACHE, json.toString()).apply()
    }

    // -------------------------------------------------------------- настройки --

    fun settings(defaults: Map<String, Any?>): Map<String, Any?> {
        val result = mutableMapOf<String, Any?>()
        defaults.forEach { (key, fallback) ->
            result[key] = when (fallback) {
                is Boolean -> settings.getBoolean(key, fallback)
                is Int -> settings.getInt(key, fallback)
                is Long -> settings.getLong(key, fallback)
                else -> settings.getString(key, fallback?.toString())
            }
        }
        return result
    }

    fun saveSettings(patch: Map<String, Any?>) {
        settings.edit().apply {
            patch.forEach { (key, value) ->
                when (value) {
                    is Boolean -> putBoolean(key, value)
                    is Int -> putInt(key, value)
                    is Long -> putLong(key, value)
                    null -> remove(key)
                    else -> putString(key, value.toString())
                }
            }
        }.apply()
    }
}
