package ru.mesh.foss.data

import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import ru.mesh.foss.core.MeshCore

/** Account-scoped, bounded snapshots for previously opened, read-only diary pages. */
class OfflineDiary(private val directory: File, private val activeStudent: () -> String?) : Interceptor {
    private val generation = AtomicLong()
    private val fallback = MutableStateFlow(false)
    val showingSavedData = fallback.asStateFlow()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val student = activeStudent()?.takeIf { it.isNotBlank() }
        val path = request.url.encodedPath
        if (student == null || request.method != "GET" || !eligible(path) || request.header("Authorization").isNullOrBlank()) {
            return chain.proceed(request)
        }
        val version = generation.get()
        val key = digest(listOf(student, request.header("Profile-Id"), request.header("X-Mes-Subsystem"),
            request.header("Accept-Language"), request.url.toString()).joinToString("\n"))
        val file = File(directory, key)
        val response = try {
            chain.proceed(request)
        } catch (e: IOException) {
            if (chain.call().isCanceled() || e !is ConnectException && e !is SocketTimeoutException &&
                e !is UnknownHostException && e !is NoRouteToHostException) throw e
            val bytes = synchronized(this) {
                if (version == generation.get() && activeStudent() == student && file.isFile && file.length() <= MAX_ENTRY) {
                    try { file.readBytes() } catch (_: IOException) { null }
                } else null
            } ?: throw e
            fallback.value = true
            return Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("Offline")
                .body(bytes.toResponseBody("application/json".toMediaType())).build()
        }
        if (!response.isSuccessful) {
            // A revoked permission or deleted record must also invalidate its snapshot.
            if (response.code in listOf(401, 403, 404)) synchronized(this) { file.delete() }
            return response
        }
        fallback.value = false
        val body = response.body
        if (body?.contentType()?.subtype?.contains("json") == true && body.contentLength() <= MAX_ENTRY) {
            try {
                val bytes = response.peekBody(MAX_ENTRY + 1).use { it.bytes() }
                if (bytes.size <= MAX_ENTRY && bytes.isNotEmpty()) synchronized(this) {
                    if (version == generation.get() && activeStudent() == student) save(file, bytes)
                }
            } catch (_: IOException) {
                // An unavailable cache must never turn a successful response into an error.
            }
        }
        return response
    }

    private fun save(file: File, bytes: ByteArray) {
        directory.mkdirs()
        val tmp = File.createTempFile("snapshot-", ".tmp", directory)
        try {
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(file)) return
        } finally {
            tmp.delete()
        }
        val entries = directory.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
        var total = 0L
        entries.forEachIndexed { index, entry ->
            total += entry.length()
            if (total > MAX_TOTAL || index >= 100) entry.delete()
        }
    }

    @Synchronized fun clear() {
        generation.incrementAndGet()
        fallback.value = false
        directory.listFiles()?.forEach { it.delete() }
    }

    companion object {
        private const val MAX_ENTRY = 1024L * 1024
        private const val MAX_TOTAL = 8L * MAX_ENTRY
        private val paths = with(MeshCore.Paths) {
            setOf(MARKS, SUBJECT_MARKS, FINAL_MARKS, ACADEMIC_YEARS, HOMEWORKS, SCHEDULE, SUBJECTS, RANK,
                ATTENDANCE, VISIT_DURATIONS, FOOD_MENU, FOOD_BALANCE, FOOD_ORDERS, FOOD_STATE,
                "/api/family/mobile/v1/notifications/search", "/api/ej/core/family/v1/periods_schedules")
        }

        internal fun eligible(path: String) = path in paths || path.startsWith("/portfolio/app/persons/") ||
            path.startsWith("/api/family/mobile/v1/lesson_schedule_items/")

        private fun digest(key: String): String = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}
