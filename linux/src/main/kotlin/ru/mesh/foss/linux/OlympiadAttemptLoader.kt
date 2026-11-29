package ru.mesh.foss.linux

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.mesh.foss.core.cdz.CdzResultTask
import ru.mesh.foss.core.cdz.parseResultTasks
import ru.mesh.foss.core.olympiads.OlympiadAttemptIds
import ru.mesh.foss.core.olympiads.OlympiadAttemptLink
import ru.mesh.foss.core.olympiads.ProgrammingOlympiadLink
import ru.mesh.foss.core.olympiads.ProgrammingResultData
import ru.mesh.foss.core.olympiads.toResultData
import ru.mesh.foss.data.UchebnikContestClient
import ru.mesh.foss.data.VrlabsResultClient

/** Готовый нативный результат попытки: сводка и задания. */
data class OlympiadAttemptData(
    val info: JSONObject?,
    val tasks: List<CdzResultTask>,
    val programming: ProgrammingResultData? = null,
)

/**
 * Загружает результат олимпиадной попытки по ссылке из `detailsUrl`.
 * Только чтение: попытка не создаётся и не завершается.
 */
suspend fun loadOlympiadAttempt(store: LinuxSessionStore, link: String): OlympiadAttemptData =
    withContext(Dispatchers.IO) {
        val programming = ProgrammingOlympiadLink.parse(link)
        if (programming != null) {
            val session = cdzClient(store, programming.pageUrl)
            val payload = VrlabsResultClient(session).load(
                competitionId = programming.competitionId,
                assignmentId = programming.assignmentId,
                pageUrl = programming.pageUrl,
            )
            return@withContext OlympiadAttemptData(
                info = null,
                tasks = emptyList(),
                programming = payload.toResultData(),
            )
        }

        val ids = OlympiadAttemptLink.parse(link)
            ?: throw IllegalArgumentException("bad olympiad details link")
        // Для launcher-ссылки Referer должен быть страницей uchebnik,
        // иначе refresh/webtests могут ответить 401.
        val session = cdzClient(store, pageUrlFor(link, ids))
        val response = UchebnikContestClient(session).attempt(ids.challengeId, ids.attemptId)

        // Gson уже разобрал сетевой ответ; JSONObject — только мост к общему
        // рендеру результата ЦДЗ, а не сетевой парсер.
        val raw = JSONObject(Gson().toJson(response))
        val info = raw.optJSONObject("attempt_info")
            ?: throw IllegalStateException("olympiad attempt has no attempt_info")
        val tasks = parseResultTasks(raw)
        if (tasks.isEmpty()) throw IllegalStateException("olympiad attempt has no tasks")
        OlympiadAttemptData(info = info, tasks = tasks)
    }

private fun pageUrlFor(link: String, ids: OlympiadAttemptIds): String {
    val uri = runCatching { java.net.URI(link.trim()) }.getOrNull()
    val host = uri?.host.orEmpty().lowercase()
    val path = uri?.path.orEmpty().lowercase()
    val direct = (host == "uchebnik.mos.ru" || host.endsWith(".uchebnik.mos.ru")) &&
        (path.startsWith("/contests/challenge/") || path.startsWith("/exam/challenge/"))
    return if (direct) link else ids.pageUrl
}
