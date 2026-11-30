package ru.mesh.foss.core

import ru.mesh.foss.data.model.AttendanceDay
import ru.mesh.foss.data.model.AttendanceLesson

internal enum class AttendanceFilter(val label: Words) {
    ALL(Words.AllItems), EXCUSED(Words.ExcusedAbsence), UNEXCUSED(Words.UnexcusedAbsence), PLANNED(Words.PlannedAbsence);

    fun apply(days: List<AttendanceDay>): List<AttendanceDay> {
        if (this == ALL) return days
        return days.mapNotNull { day ->
            if (day.lessons.isEmpty()) day.takeIf { classify(day, null) == this }
            else day.lessons.filter { classify(day, it) == this }.takeIf { it.isNotEmpty() }?.let { day.copy(lessons = it) }
        }
    }

    private fun classify(day: AttendanceDay, lesson: AttendanceLesson?): AttendanceFilter {
        val reason = lesson?.reasonId ?: day.reasonId
        return when {
            day.notified == true || lesson?.notified == true || reason == 6 || reason == 9 -> PLANNED
            !lesson?.healthStatus.isNullOrBlank() || reason in setOf(1, 2, 3, 5, 7, 10, 11, 12) -> EXCUSED
            else -> UNEXCUSED
        }
    }
}
