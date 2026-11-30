package ru.mesh.foss.core

import java.security.MessageDigest
import ru.mesh.foss.data.model.DiaryEvent

internal data class MarkAlertOptions(
    val newGrade: Boolean = true,
    val changed: Boolean = true,
    val points: Boolean = true,
    val deadlines: Boolean = false,
    val finals: Boolean = false,
    val birthdays: Boolean = false,
    val quiet: Boolean = true,
    val values: Set<Int> = (1..5).toSet(),
    val minutes: Int = 30,
) {
    fun quietAt(hour: Int) = quiet && (hour >= 22 || hour < 8)
    fun notifyEvent(event: DiaryEvent): Boolean {
        val raw = event.newMark?.trim().orEmpty()
        val value = raw.trimEnd('.', '*').toIntOrNull()
        if (value != null && value in 1..5 && value !in values) return false
        return when (event.type) {
            "create_mark" -> if (event.point == true || raw.endsWith(".")) points else newGrade
            "update_mark", "delete_mark", "create_mark_comment", "update_mark_comment" -> changed
            else -> false
        }
    }
}

internal data class MarkChanges(val seen: List<String>, val count: Int) {
    companion object {
        private val types = setOf("create_mark", "update_mark", "delete_mark", "create_mark_comment", "update_mark_comment")

        fun fingerprint(key: String): String = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }

        fun from(events: List<DiaryEvent>, previous: List<String>?, options: MarkAlertOptions = MarkAlertOptions()): MarkChanges {
            val current = events.asSequence().filter { it.type in types }.sortedByDescending { it.date }.map {
                val key = it.id ?: listOf(it.type, it.date, it.subject, it.form, it.oldMark, it.newMark, it.markComment)
                    .joinToString("\u0000")
                fingerprint(key) to options.notifyEvent(it)
            }.distinctBy { it.first }.take(512).toList()
            val seen = previous.orEmpty().toSet()
            return MarkChanges((current.map { it.first } + previous.orEmpty()).distinct().take(512),
                if (previous == null) 0 else current.count { (digest, matches) -> matches && digest !in seen })
        }

        fun finals(current: List<String>, previous: List<String>?): MarkChanges {
            val seen = current.map(::fingerprint).distinct()
            return MarkChanges(seen, if (previous == null) 0 else (seen.toSet() - previous.toSet()).size)
        }
    }
}
