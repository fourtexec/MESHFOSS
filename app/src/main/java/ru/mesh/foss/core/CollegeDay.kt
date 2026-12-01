package ru.mesh.foss.core

import ru.mesh.foss.data.model.CalendarSlot

internal data class CollegePeriodSlot(val subject: String, val start: String?, val finish: String?,
                                     val source: String?, val cancelled: Boolean)

internal data class CollegeDay(val pairs: Int, val arrival: Int?) {
    val shortDay get() = pairs in 1..2
}

private fun clockMinutes(value: String?): Int? {
    val time = value?.substringAfter('T')?.trim() ?: return null
    val pieces = time.split(':', limit = 3)
    val hour = pieces.getOrNull(0)?.toIntOrNull()?.takeIf { it in 0..23 } ?: return null
    val minute = pieces.getOrNull(1)?.take(2)?.toIntOrNull()?.takeIf { it in 0..59 } ?: return null
    return hour * 60 + minute
}

internal fun collegeDay(slots: List<CollegePeriodSlot>): CollegeDay {
    val active = slots.filter {
        !it.cancelled && it.subject.isNotBlank() && visibleScheduleSource(it.source, hideExtra = true) &&
            !it.source.equals("LOCAL_CLUB", ignoreCase = true)
    }.sortedBy { clockMinutes(it.start) ?: Int.MAX_VALUE }
    val start = active.firstOrNull()?.let { clockMinutes(it.start) }
    val arrival = start?.let { when {
        it < 600 -> 1
        it < 720 -> 2
        it < 840 -> 3
        else -> 4
    } }
    fun shortLesson(slot: CollegePeriodSlot): Boolean {
        val begin = clockMinutes(slot.start) ?: return false
        val end = clockMinutes(slot.finish) ?: return false
        return end - begin in 1..55
    }
    var index = 0
    var pairs = 0
    while (index < active.size) {
        val first = active[index++]
        val next = active.getOrNull(index)
        if (next != null && first.subject.trim().equals(next.subject.trim(), true) && shortLesson(first) && shortLesson(next)) {
            val gap = requireNotNull(clockMinutes(next.start)) - requireNotNull(clockMinutes(first.finish))
            if (gap in 0..15) index++
        }
        pairs++
    }
    return CollegeDay(pairs, arrival)
}

internal fun collegeWeek(events: List<CalendarSlot>) = events.filter { !it.start.isNullOrBlank() }
    .groupBy { it.start.orEmpty().take(10) }.mapValues { (_, rows) ->
        collegeDay(rows.map { CollegePeriodSlot(it.subject.orEmpty(), it.start, it.finish, it.source, it.cancelled == true) })
    }

internal fun collegeBuilding(details: String?, scheduled: String?): String? =
    listOf(details, scheduled).firstNotNullOfOrNull { it?.trim()?.takeUnless { text -> text.isBlank() || text.equals("null", true) } }
