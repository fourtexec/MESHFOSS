package ru.mesh.foss.core

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Классификация материалов домашнего задания и отображение результатов из LRS. */
object MeshCdz {
    const val WORK_TYPE_HOMEWORK = "1"

    const val TYPE_FIZIKON = "fizikon_module"
    const val TYPE_TEST_TASK = "test_task_binding"
    const val TYPE_TEST_SPEC = "test_spec_binding"

    private val KNOWN_TYPES = setOf(TYPE_FIZIKON, TYPE_TEST_TASK, TYPE_TEST_SPEC)
    private val ATTACHMENT_TYPES = setOf("attachment", "attachments", "file", "files")

    /** Серверная классификация материала в дневнике. */
    fun isCdz(material: JSONObject): Boolean {
        val type = material.optString("type").lowercase(Locale.US)
        if (type in ATTACHMENT_TYPES) return false
        if (material.optString("uuid").isBlank()) return false
        return type in KNOWN_TYPES ||
            material.optString("selected_mode").equals("execute", ignoreCase = true) ||
            material.optInt("action_id") == 1
    }

    /** Only ordinary homework entries support attachments and manual completion. */
    fun ordinaryEntry(homework: JSONObject): String? {
        val materials = homework.optJSONArray("materials") ?: return null
        for (i in 0 until materials.length()) {
            val material = materials.optJSONObject(i) ?: return null
            if (material.optBoolean("isCdz") || material.optString("type").lowercase(Locale.US) in KNOWN_TYPES ||
                material.optString("selectedMode").equals("execute", true) || material.optInt("actionId") == 1) return null
        }
        return homework.optString("entryStudentId").takeIf { it.isNotBlank() && it != "null" }
    }

    /** Only server-classified media may use the mobile media viewer. */
    fun isViewableMedia(material: JSONObject): Boolean =
        !material.optBoolean("isCdz") && material.optString("type").lowercase(Locale.US) in
            setOf("atomic_object", "video", "video_file") && !material.optString("selectedMode").equals("execute", true) &&
            material.optInt("actionId") != 1

    /**
     * Подпись типа как в веб-дневнике («Самостоятельная работа», «Задание»,
     * «Тематический тест»). Для неизвестных типов — `type_name` из ответа МЭШ.
     */
    fun typeLabel(type: String?, fallback: String?): String = when (type?.lowercase(Locale.US)) {
        TYPE_FIZIKON -> Words.CdzSelfWork.text
        TYPE_TEST_TASK -> Words.CdzTask.text
        TYPE_TEST_SPEC -> Words.CdzThematicTest.text
        else -> fallback?.trim().orEmpty()
    }

    // ------------------------------------------------------------------ §6 LRS --

    /**
     * Параметр `context` запроса LRS. `work_id` — `homework_entry_id`
     * (не `homework_entry_student_id`), `work_type` — строка "1".
     */
    fun lrsContext(materialId: String, personId: String, homeworkEntryId: String): String {
        val workId: Any = homeworkEntryId.toLongOrNull() ?: homeworkEntryId
        // Порядок ключей как у веб-дневника.
        return "{" +
            "\"material_id\":${JSONObject.quote(materialId)}," +
            "\"person_id\":${JSONObject.quote(personId)}," +
            "\"work_type\":\"$WORK_TYPE_HOMEWORK\"," +
            "\"work_id\":${if (workId is Long) workId.toString() else JSONObject.quote(workId.toString())}" +
            "}"
    }

    /**
     * Страница результатов LRS → статус материала.
     *
     * Пустой `content` — «не выполнено». Из нескольких попыток берём завершённую
     * (`final`), а среди них — самую позднюю.
     */
    fun normalizeLrsResults(json: JSONObject?): JSONObject {
        val content = json?.optJSONArray("content") ?: JSONArray()
        val attempts = (0 until content.length()).mapNotNull { content.optJSONObject(it) }
        if (attempts.isEmpty()) {
            return JSONObject()
                .put("done", false)
                .put("started", false)
                .put("attempts", 0)
        }
        val best = attempts
            .sortedWith(
                compareByDescending<JSONObject> { isFinished(it) }
                    .thenByDescending { it.optString("started_at") }
            )
            .first()

        var score: Double? = null
        var maxScore: Double? = null
        val items = best.optJSONArray("items")
        if (items != null && items.length() > 0) {
            var sum = 0.0
            var max = 0.0
            var any = false
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                MeshCore.asNullableDouble(item.opt("score"))?.let { sum += it; any = true }
                MeshCore.asNullableDouble(item.opt("max_score"))?.let { max += it; any = true }
            }
            if (any) {
                score = sum
                maxScore = max
            }
        }
        if (score == null) {
            score = MeshCore.asNullableDouble(best.opt("score"))
            maxScore = MeshCore.asNullableDouble(best.opt("max_score"))
        }

        val done = isFinished(best)
        fun url(key: String): String = best.optString(key).trim().let { if (it == "null") "" else it }
        return JSONObject()
            .put("done", done)
            .put("started", true)
            .put("success", if (best.has("success") && !best.isNull("success")) best.optBoolean("success") else JSONObject.NULL)
            .put("status", best.optInt("status"))
            .put("startedAt", best.optString("started_at").let { if (it == "null") "" else it })
            .put("duration", MeshCore.asNullableInt(best.opt("duration")) ?: JSONObject.NULL)
            .put("score", score ?: JSONObject.NULL)
            .put("maxScore", maxScore ?: JSONObject.NULL)
            .put("mark", MeshCore.asNullableInt(best.opt("recommended_mark")) ?: JSONObject.NULL)
            .put("markScale", MeshCore.asNullableInt(best.opt("recommended_mark_scale")) ?: JSONObject.NULL)
            .put("resultUrl", url("url_details"))
            .put("improveUrl", url("url_improve"))
            .put("registration", best.optString("registration"))
            .put("attempts", attempts.size)
    }

    /** status 2 — завершено; `final: true` тоже означает итоговую попытку. */
    private fun isFinished(attempt: JSONObject): Boolean =
        attempt.optBoolean("final") || attempt.optInt("status") == 2

    // ---------------------------------------------------------------- подписи --

    /** «Выполнено 20 ноя в 18:39 за 1 м 46 с» / «Начато, не завершено» / «Не выполнено». */
    fun statusText(result: JSONObject?, timeZone: TimeZone = TimeZone.getDefault()): String {
        if (result == null) return ""
        if (!result.optBoolean("started")) return Words.CdzNotCompleted.text
        if (!result.optBoolean("done")) return Words.CdzInProgress.text
        val started = result.optString("startedAt")
        val parsed = parseInstant(started)
        val base = if (parsed != null) {
            Words.CdzCompletedAt(dayMonth(parsed, timeZone), clock(parsed, timeZone))
        } else {
            Words.CdzCompleted.text
        }
        val duration = MeshCore.asNullableInt(result.opt("duration"))
        return if (duration != null && duration > 0) "$base ${Words.CdzInDuration(formatDuration(duration))}" else base
    }

    /** «1/1 баллов» или пустая строка, если баллов нет. */
    fun scoreText(result: JSONObject?): String {
        if (result == null || !result.optBoolean("done")) return ""
        val score = MeshCore.asNullableDouble(result.opt("score")) ?: return ""
        val max = MeshCore.asNullableDouble(result.opt("maxScore"))
        val left = MeshCore.asString(MeshCore.round(score, 1))
        return if (max != null && max > 0) {
            Words.CdzScore(left, MeshCore.asString(MeshCore.round(max, 1)))
        } else {
            Words.CdzScoreOnly(left)
        }
    }

    /** 106 → «1 м 46 с», 3720 → «1 ч 2 м», 40 → «40 с». */
    fun formatDuration(seconds: Int): String {
        if (seconds <= 0) return Words.DurationSeconds(0)
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return when {
            h > 0 -> listOfNotNull(Words.DurationHours(h), if (m > 0) Words.DurationMinutes(m) else null).joinToString(" ")
            m > 0 -> listOfNotNull(Words.DurationMinutes(m), if (s > 0) Words.DurationSeconds(s) else null).joinToString(" ")
            else -> Words.DurationSeconds(s)
        }
    }

    /** ISO-8601 с долями секунды и `Z`/смещением → миллисекунды UTC. */
    fun parseInstant(raw: String?): Long? {
        val text = raw?.trim().orEmpty()
        val match = Regex("^(\\d{4}-\\d{2}-\\d{2})[T ](\\d{2}:\\d{2}(?::\\d{2})?)(?:\\.\\d+)?(Z|[+-]\\d{2}:?\\d{2})?$")
            .find(text) ?: return null
        val (date, time, zone) = match.destructured
        val fullTime = if (time.length == 5) "$time:00" else time
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        format.timeZone = when {
            zone.isBlank() || zone == "Z" -> TimeZone.getTimeZone("UTC")
            else -> TimeZone.getTimeZone("GMT" + zone.let { if (it.contains(':')) it else it.substring(0, 3) + ":" + it.substring(3) })
        }
        return runCatching { format.parse("${date}T$fullTime")?.time }.getOrNull()
    }

    private val RU_MONTHS_SHORT = listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")

    private fun dayMonth(millis: Long, timeZone: TimeZone): String {
        val calendar = java.util.Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        if (UiLanguage.code == "ru") {
            return "${calendar.get(java.util.Calendar.DAY_OF_MONTH)} ${RU_MONTHS_SHORT[calendar.get(java.util.Calendar.MONTH)]}"
        }
        return SimpleDateFormat("d MMM", UiLanguage.locale).apply { this.timeZone = timeZone }.format(millis)
    }

    private fun clock(millis: Long, timeZone: TimeZone): String =
        SimpleDateFormat("HH:mm", Locale.US).apply { this.timeZone = timeZone }.format(millis)
}
