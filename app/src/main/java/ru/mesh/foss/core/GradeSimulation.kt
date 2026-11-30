package ru.mesh.foss.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

internal data class SimulatedGrade(val value: Double, val weight: Double, val label: String = "", val included: Boolean = true)

internal data class GradeThresholds(val three: Double = 2.6, val four: Double = 3.6, val five: Double = 4.6) {
    val valid get() = three in 2.0..3.0 && four in 3.0..4.0 && five in 4.0..5.0 && three < four && four < five
    fun forGrade(grade: Int) = when (grade) {
        5 -> five
        4 -> four
        else -> three
    }
}

/** Keep unrounded totals so a displayed approximation never changes the projected period grade. */
internal class GradeSimulation(marks: List<SimulatedGrade>, weighted: Boolean) {
    private val weights = marks.filter { it.included && it.value in 1.0..5.0 && it.weight.isFinite() && it.weight > 0 }
        .map { BigDecimal.valueOf(it.value) to BigDecimal.valueOf(if (weighted) it.weight else 1.0) }
    private val total = weights.fold(BigDecimal.ZERO) { sum, (value, weight) -> sum + value * weight }
    private val weight = weights.fold(BigDecimal.ZERO) { sum, entry -> sum + entry.second }
    val average: Double? get() = if (weight.signum() == 0) null else total.divide(weight, MathContext.DECIMAL64).toDouble()

    fun predicted(limits: GradeThresholds): Int? = if (weight.signum() == 0 || !limits.valid) null else
        (5 downTo 3).firstOrNull { total >= weight * BigDecimal.valueOf(limits.forGrade(it)) } ?: 2

    fun needed(target: Double, nextValue: Int, nextWeight: Int): Int? {
        if (target !in 2.0..5.0 || nextWeight <= 0 || nextValue !in 1..5) return null
        val goal = BigDecimal.valueOf(target)
        if (weight.signum() == 0) return if (nextValue >= target) 1 else null
        val deficit = goal * weight - total
        if (deficit.signum() <= 0) return 0
        val gain = (nextValue.toBigDecimal() - goal) * nextWeight.toBigDecimal()
        if (gain.signum() <= 0) return null
        return boundedCount(deficit, gain, RoundingMode.CEILING)
    }

    fun margin(target: Double, nextValue: Int, nextWeight: Int): Int? {
        if (target !in 2.0..5.0 || nextWeight <= 0 || nextValue !in 1..5 || weight.signum() == 0) return null
        val goal = BigDecimal.valueOf(target)
        val surplus = total - goal * weight
        if (surplus.signum() < 0) return 0
        val loss = (goal - nextValue.toBigDecimal()) * nextWeight.toBigDecimal()
        if (loss.signum() <= 0) return null
        return boundedCount(surplus, loss, RoundingMode.FLOOR)
    }

    private fun boundedCount(numerator: BigDecimal, denominator: BigDecimal, rounding: RoundingMode) =
        numerator.divide(denominator, 0, rounding).takeIf { it <= Int.MAX_VALUE.toBigDecimal() }?.toInt()
}
