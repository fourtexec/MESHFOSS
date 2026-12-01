package ru.mesh.foss.core

import java.math.BigDecimal
import java.math.RoundingMode

/** Number of additional weight-one fives needed to reach the exact target. */
internal fun fivesNeeded(marks: List<Pair<Double, Double>>, target: Double): Int? {
    if (!target.isFinite() || target !in 2.0..5.0) return null
    val valid = marks.filter { (value, weight) -> value in 1.0..5.0 && weight.isFinite() && weight > 0 }
    if (valid.isEmpty()) return null
    val goal = BigDecimal.valueOf(target)
    val deficit = valid.fold(BigDecimal.ZERO) { acc, (value, weight) ->
        acc + (goal - BigDecimal.valueOf(value)) * BigDecimal.valueOf(weight)
    }
    if (deficit.signum() <= 0) return 0
    val gain = BigDecimal.valueOf(5) - goal
    if (gain.signum() == 0) return null
    val count = deficit.divide(gain, 0, RoundingMode.CEILING)
    return count.takeIf { it <= BigDecimal.valueOf(Int.MAX_VALUE.toLong()) }?.toInt()
}

/** Marks with a point enter the average on the day after their deadline. */
internal fun effectiveGrade(raw: String, point: Boolean, deadline: String?, today: String): Double? {
    val corrected = raw.endsWith('*')
    val number = raw.removeSuffix("*").removeSuffix(".").replace(',', '.').toDoubleOrNull()
        ?.takeIf { it.isFinite() }
    if (corrected || (!point && !raw.endsWith('.'))) return number
    if (deadline.isNullOrBlank() || deadline >= today) return null
    return number ?: 2.0
}

internal enum class PointStatus { NONE, OPEN, EXPIRED, CORRECTED }

internal data class MarkPoint(val status: PointStatus, val deadline: String?, val grade: Double?)

internal fun markPoint(raw: String, isPoint: Boolean, pointDate: String?, lessonDate: String?, today: String,
                       previouslyPoint: Boolean = false): MarkPoint {
    val deadline = pointDate?.takeIf(String::isNotBlank)?.let(MeshCore::toIso)
    val point = isPoint || deadline != null || raw.endsWith('.')
    val due = deadline ?: lessonDate?.takeIf { point && it.isNotBlank() }?.let { MeshCore.addDays(MeshCore.toIso(it), 14) }
    val corrected = raw.endsWith('*') || previouslyPoint && !point
    val status = when {
        corrected -> PointStatus.CORRECTED
        !point -> PointStatus.NONE
        due != null && due < today -> PointStatus.EXPIRED
        else -> PointStatus.OPEN
    }
    return MarkPoint(status, due, effectiveGrade(raw, point && !corrected, due, today))
}
