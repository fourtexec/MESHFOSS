package ru.mesh.foss.core

import ru.mesh.foss.data.model.MedicalRecord
import ru.mesh.foss.data.model.StudentCardQrDTO
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class MedicalInterval(val type: String, val from: String, val to: String)

fun medicalIntervals(records: List<MedicalRecord>): List<MedicalInterval> {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return records.groupBy { it.type.orEmpty() }.flatMap { (type, rows) ->
        val periods = mutableListOf<MedicalInterval>()
        var last: Long? = null
        for (date in rows.mapNotNull { it.date?.take(10) }.distinct().sorted()) {
            val parsed = runCatching { parser.parse(date) }.getOrNull() ?: continue
            if (parser.format(parsed) != date) continue
            val gap = if (type == "SICK") 3 else 1
            if (last == null || parsed.time - last > gap * 86_400_000L) {
                periods += MedicalInterval(type, date, date)
            } else {
                periods[periods.lastIndex] = periods.last().copy(to = date)
            }
            last = parsed.time
        }
        periods
    }.sortedByDescending { it.to }
}

fun studyWebLink(raw: String?): String? {
    val uri = runCatching { URI(raw?.trim().orEmpty()) }.getOrNull() ?: return null
    return uri.toASCIIString().takeIf { uri.scheme.equals("https", true) && !uri.host.isNullOrBlank() && uri.userInfo == null }
}

fun studentQrExpiry(qr: StudentCardQrDTO, receivedAt: Long): Long? {
    val ttl = qr.ttlSeconds?.let { receivedAt + it.coerceAtLeast(0) * 1000L }
    val expiry = qr.expiresAt?.let(DateText::parse)?.time
    return listOfNotNull(ttl, expiry).minOrNull()
}

internal fun visibleScheduleSource(source: String?, hideExtra: Boolean): Boolean =
    !hideExtra || !(source.equals("AE", true) || source.equals("EC", true))

internal fun schoolDays(events: List<ru.mesh.foss.data.model.CalendarSlot>, hideExtra: Boolean): Set<String> =
    events.filter { visibleScheduleSource(it.source, hideExtra) }.mapNotNull { it.start?.take(10) }.toSet()
