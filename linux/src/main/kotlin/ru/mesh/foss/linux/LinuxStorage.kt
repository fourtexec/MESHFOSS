package ru.mesh.foss.linux

import ru.mesh.foss.core.MeshLog
import ru.mesh.foss.data.CookieJson
import ru.mesh.foss.data.CookieRefresh
import ru.mesh.foss.data.update.ReleaseFeed

import org.json.JSONObject
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.PosixFilePermission
import java.util.UUID

/** Версия клиента. Дублируется в build.gradle.kts nativeDistributions. */
const val MESHFOSS_VERSION = "2.7.2"

/**
 * Пути Linux-клиента.
 *
 * Всё лежит в папке приложения (portable-режим):
 * 1. `MESHFOSS_HOME` или `-Dmeshfoss.home` — если заданы явно;
 * 2. иначе — корень проекта (папка с `settings.gradle.kts`) либо текущая
 *    рабочая папка;
 * 3. если папка недоступна для записи (например, deb установлен в `/opt`),
 *    используется `$XDG_DATA_HOME/meshfoss`, чтобы приложение не падало.
 */
object LinuxPaths {
    private fun xdg(env: String, fallback: String): Path {
        val value = System.getenv(env)?.takeIf { it.isNotBlank() }
        return if (value != null) {
            Paths.get(value)
        } else {
            Paths.get(System.getProperty("user.home"), fallback)
        }
    }

    private val xdgData: Path = xdg("XDG_DATA_HOME", ".local/share").resolve("meshfoss")
    private val xdgState: Path = xdg("XDG_STATE_HOME", ".local/state").resolve("meshfoss")
    private val xdgConfig: Path = xdg("XDG_CONFIG_HOME", ".config").resolve("meshfoss")

    private fun canWrite(dir: Path): Boolean = runCatching {
        Files.createDirectories(dir)
        val probe = Files.createTempFile(dir, ".write-probe", ".tmp")
        Files.deleteIfExists(probe)
        true
    }.getOrDefault(false)

    /** Явный домен: env → системное свойство → корень проекта → рабочая папка. */
    private fun resolveHome(): Path {
        val explicit = System.getenv("MESHFOSS_HOME")?.takeIf { it.isNotBlank() }
            ?: System.getProperty("meshfoss.home")?.takeIf { it.isNotBlank() }
        if (explicit != null) return Paths.get(explicit).toAbsolutePath().normalize()

        var dir: Path? = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize()
        while (dir != null) {
            if (Files.exists(dir.resolve("settings.gradle.kts"))) return dir
            dir = dir.parent
        }
        return Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize()
    }

    val home: Path = resolveHome().let { if (canWrite(it)) it else xdgData }

    // Все данные — в одной папке приложения.
    val dataDir: Path get() = home
    val stateDir: Path get() = home
    val configDir: Path get() = home

    fun ensureDirs() {
        runCatching { Files.createDirectories(home) }
        restrict(home, directory = true)
        migrateFromXdg()
    }

    /** Однократный перенос данных из старых XDG-путей, чтобы не терять сессию. */
    private fun migrateFromXdg() {
        if (home == xdgData) return
        val candidates = buildList {
            add(xdgData.resolve("session.json"))
            add(xdgData.resolve("accounts.json"))
            add(xdgData.resolve("analytics_id"))
            add(xdgData.resolve("analytics_state.json"))
            add(xdgData.resolve("analytics_queue.jsonl"))
            add(xdgConfig.resolve("settings.json"))
            runCatching {
                Files.list(xdgData).use { stream ->
                    stream.filter { it.fileName.toString().startsWith("session_") }
                        .forEach { add(it) }
                }
            }
        }
        candidates.forEach { from ->
            val to = home.resolve(from.fileName.toString())
            if (!Files.exists(from) || Files.exists(to)) return@forEach
            runCatching {
                Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING)
                restrict(to)
                // Перенос, а не копия: старые XDG-файлы больше не нужны,
                // чтобы токены не оставались в двух местах.
                Files.deleteIfExists(from)
            }
        }
    }

    fun sessionFile(scope: String): Path =
        dataDir.resolve(if (scope.isBlank()) "session.json" else "session_$scope.json")

    val accountsFile: Path get() = dataDir.resolve("accounts.json")
    val settingsFile: Path get() = configDir.resolve("settings.json")
    val logFile: Path get() = stateDir.resolve("mesh.log")
}

fun restrict(path: Path, directory: Boolean = false) {
    runCatching {
        val permissions = if (directory) {
            setOf(
                PosixFilePermission.OWNER_READ,
                PosixFilePermission.OWNER_WRITE,
                PosixFilePermission.OWNER_EXECUTE,
            )
        } else {
            setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE)
        }
        Files.setPosixFilePermissions(path, permissions)
    }
}

/**
 * Файловая сессия Linux-клиента. Формат совместим по смыслу с Android
 * SessionStore, но без SharedPreferences и Keystore: файл `0600` в
 * `$XDG_DATA_HOME/meshfoss`.
 */
/** 16 hex-символов в верхнем регистре — как ANDROID_ID у официального клиента. */
private fun freshDeviceId(): String =
    UUID.randomUUID().toString().replace("-", "").take(16).uppercase()

class LinuxSessionStore(val scope: String = "") {
    private val file: Path = LinuxPaths.sessionFile(scope)

    var token: String? = null
    var authCookies: String = ""
    var studentId: String? = null
    var personId: String? = null
    var studentName: String? = null
    var parentName: String? = null
    var deviceId: String = ""
    var lastRefresh: Long = 0L

    init {
        LinuxPaths.ensureDirs()
        load()
    }

    fun load() {
        if (!Files.exists(file)) {
            deviceId = freshDeviceId()
            return
        }
        runCatching {
            val json = JSONObject(Files.readString(file))
            token = json.optString("token").takeIf { it.isNotBlank() }
            authCookies = json.optString("authCookies")
            studentId = json.optString("studentId").takeIf { it.isNotBlank() }
            personId = json.optString("personId").takeIf { it.isNotBlank() }
            studentName = json.optString("studentName").takeIf { it.isNotBlank() }
            parentName = json.optString("parentName").takeIf { it.isNotBlank() }
            // id.mos.ru привязывает документы к ANDROID_ID в ВЕРХНЕМ регистре:
            // с UUID в нижнем регистре settings принимаются, а документ отдаёт 500.
            deviceId = json.optString("deviceId")
                .uppercase()
                .takeIf { it.matches(Regex("^[0-9A-F]{16}$")) }
                ?: freshDeviceId()
            lastRefresh = json.optLong("lastRefresh")
        }.onFailure {
            deviceId = freshDeviceId()
        }
    }

    fun save() {
        runCatching {
            LinuxPaths.ensureDirs()
            val json = JSONObject()
                .put("token", token ?: "")
                .put("authCookies", authCookies)
                .put("studentId", studentId ?: "")
                .put("personId", personId ?: "")
                .put("studentName", studentName ?: "")
                .put("parentName", parentName ?: "")
                .put("deviceId", deviceId)
                .put("lastRefresh", lastRefresh)
            val temp = file.resolveSibling(file.fileName.toString() + ".tmp")
            Files.writeString(temp, json.toString(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)
            restrict(temp)
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING)
        }
    }

    fun cookieJar(): MutableMap<String, String> = CookieJson.parse(authCookies).toMutableMap()

    fun cookieAupdToken(): String? = cookieJar()["aupd_token"]?.takeIf { it.isNotBlank() }

    fun updateCookies(jar: Map<String, String>) {
        authCookies = JSONObject(jar as Map<*, *>).toString()
        jar["aupd_token"]?.takeIf { it.isNotBlank() }?.let { token = it }
        save()
    }

    fun refreshTokenWithCookies(): String? {
        val result = CookieRefresh.refresh(cookieJar()) ?: return null
        authCookies = JSONObject(result.jar as Map<*, *>).toString()
        token = result.token
        lastRefresh = System.currentTimeMillis()
        save()
        return result.token
    }
}

/** Список аккаунтов. У каждого — собственный файл сессии. */
class LinuxAccountRegistry {
    data class Account(val scope: String, val title: String)

    var activeScope: String = ""
        private set

    private val entries = mutableListOf<Account>()

    init {
        LinuxPaths.ensureDirs()
        load()
    }

    private fun load() {
        if (!Files.exists(LinuxPaths.accountsFile)) {
            entries += Account("", "Основной")
            save()
            return
        }
        runCatching {
            val json = JSONObject(Files.readString(LinuxPaths.accountsFile))
            activeScope = json.optString("active")
            val array = json.optJSONArray("accounts") ?: return@runCatching
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                entries += Account(item.optString("scope"), item.optString("title"))
            }
        }
        if (entries.isEmpty()) entries += Account("", "Основной")
        if (entries.none { it.scope == activeScope }) activeScope = entries.first().scope
    }

    private fun save() {
        runCatching {
            val array = org.json.JSONArray()
            entries.forEach { array.put(JSONObject().put("scope", it.scope).put("title", it.title)) }
            val json = JSONObject().put("active", activeScope).put("accounts", array)
            Files.writeString(LinuxPaths.accountsFile, json.toString())
            restrict(LinuxPaths.accountsFile)
        }
    }

    fun accounts(): List<Account> = entries.toList()

    fun setActive(scope: String) {
        activeScope = scope
        save()
    }

    /** Новый аккаунт: отдельные файл сессии, токены и cookie. */
    fun add(title: String = "Аккаунт"): Account {
        val scope = UUID.randomUUID().toString().take(8)
        val account = Account(scope, title)
        entries += account
        activeScope = scope
        save()
        return account
    }

    fun rename(scope: String, title: String) {
        val index = entries.indexOfFirst { it.scope == scope }
        if (index < 0) return
        entries[index] = entries[index].copy(title = title)
        save()
    }

    /** Удаление аккаунта вместе с его файлом сессии. */
    fun remove(scope: String): Boolean {
        if (entries.size <= 1) return false
        entries.removeAll { it.scope == scope }
        runCatching { Files.deleteIfExists(LinuxPaths.sessionFile(scope)) }
        if (activeScope == scope) activeScope = entries.first().scope
        save()
        return true
    }
}

/** Единый журнал приложения: `mesh.log` в папке приложения. */
fun installLinuxLogging(enabled: Boolean = true) {
    LinuxPaths.ensureDirs()
    MeshLog.enabled = enabled
    if (!enabled) return
    val file = LinuxPaths.logFile
    runCatching { Files.createDirectories(file.parent) }
    // Создаём файл заранее, чтобы выставить 0600 до первой записи.
    runCatching {
        Files.writeString(file, "", StandardOpenOption.CREATE, StandardOpenOption.APPEND)
        restrict(file)
    }
    MeshLog.sink = { line ->
        runCatching {
            Files.writeString(
                file,
                line + System.lineSeparator(),
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND,
            )
        }
    }
}

/** Настройки, не относящиеся к аккаунту. */
object LinuxSettings {
    fun design(): String = runCatching {
        if (!Files.exists(LinuxPaths.settingsFile)) return@runCatching LinuxDesign.DEFAULT
        JSONObject(Files.readString(LinuxPaths.settingsFile))
            .optString("design", LinuxDesign.DEFAULT)
            .takeIf { it in LinuxDesign.all.map(Pair<String, String>::first) }
            ?: LinuxDesign.DEFAULT
    }.getOrDefault(LinuxDesign.DEFAULT)

    fun accent(): String = runCatching {
        if (!Files.exists(LinuxPaths.settingsFile)) return@runCatching LinuxAccents.DEFAULT
        JSONObject(Files.readString(LinuxPaths.settingsFile))
            .optString("accent", LinuxAccents.DEFAULT)
            .takeIf { id -> LinuxAccents.all.any { it.id == id } }
            ?: LinuxAccents.DEFAULT
    }.getOrDefault(LinuxAccents.DEFAULT)

    fun setDesign(id: String) = update { it.put("design", id) }

    fun setAccent(id: String) = update { it.put("accent", id) }

    fun updateChannel(): String = runCatching {
        if (!Files.exists(LinuxPaths.settingsFile)) return@runCatching ReleaseFeed.CHANNEL_RELEASES
        JSONObject(Files.readString(LinuxPaths.settingsFile))
            .optString("updateChannel", ReleaseFeed.CHANNEL_RELEASES)
    }.getOrDefault(ReleaseFeed.CHANNEL_RELEASES)

    fun setUpdateChannel(channel: String) = update { it.put("updateChannel", channel) }

    private fun update(change: (JSONObject) -> Unit) {
        runCatching {
            LinuxPaths.ensureDirs()
            val json = runCatching {
                JSONObject(Files.readString(LinuxPaths.settingsFile))
            }.getOrDefault(JSONObject())
            change(json)
            Files.writeString(LinuxPaths.settingsFile, json.toString())
            restrict(LinuxPaths.settingsFile)
        }
    }
}
