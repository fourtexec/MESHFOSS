package ru.mesh.foss.linux

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import ru.mesh.foss.core.MeshLog
import ru.mesh.foss.data.analytics.AnalyticsIdentity
import ru.mesh.foss.data.analytics.AnalyticsQueue
import ru.mesh.foss.data.analytics.AnalyticsReporter
import ru.mesh.foss.data.analytics.AnalyticsStateStore
import ru.mesh.foss.data.analytics.RetrofitAnalyticsTransport
import java.io.File

/**
 * Аналитика Linux-клиента.
 *
 * Правила те же, что на Android: анонимный UUID установки, install/update/active
 * и очищенные ошибки, не чаще 5 запросов в минуту. Ключ endpoint'а не хранится
 * в репозитории: он читается из `MESHFOSS_ANALYTICS_KEY` (или системного
 * свойства `meshfoss.analytics.key`). Без ключа отправка полностью отключена.
 */
object LinuxAnalytics {
    private const val ENDPOINT = "https://analytics.4mes.dpdns.org/"
    private const val KEY_ENV = "MESHFOSS_ANALYTICS_KEY"
    private const val KEY_PROPERTY = "meshfoss.analytics.key"

    @Volatile
    private var reporter: AnalyticsReporter? = null

    fun init() {
        if (reporter != null) return
        LinuxPaths.ensureDirs()
        val key = (System.getenv(KEY_ENV) ?: System.getProperty(KEY_PROPERTY) ?: "").trim()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val instance = AnalyticsReporter(
            identity = AnalyticsIdentity(File(LinuxPaths.dataDir.toFile(), "analytics_id")),
            stateStore = AnalyticsStateStore(File(LinuxPaths.dataDir.toFile(), "analytics_state.json")),
            queue = AnalyticsQueue(File(LinuxPaths.dataDir.toFile(), "analytics_queue.jsonl")),
            transport = if (key.isBlank()) null else RetrofitAnalyticsTransport(ENDPOINT, key),
            app = "ru.mesh.foss.linux",
            version = MESHFOSS_VERSION,
            device = deviceName(),
            os = "Linux ${System.getProperty("os.arch").orEmpty()}".trim(),
            scope = scope,
        )
        reporter = instance
        MeshLog.errorSink = { tag, error -> instance.recordError(tag, error) }
        installCrashHandler(instance)
    }

    fun reportLaunch() {
        reporter?.reportLaunch()
    }

    fun recordError(tag: String, error: Throwable) {
        reporter?.recordError(tag, error)
    }

    private fun installCrashHandler(instance: AnalyticsReporter) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            // Ошибка уходит в очередь на диске и отправится при следующем запуске.
            runCatching { instance.recordError("CRASH", error) }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun deviceName(): String {
        val desktop = System.getenv("XDG_CURRENT_DESKTOP")?.trim().orEmpty()
        val session = System.getenv("XDG_SESSION_TYPE")?.trim().orEmpty()
        return listOf("Linux", session, desktop)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .take(80)
    }
}
