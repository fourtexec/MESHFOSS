package ru.mesh.foss.core

import kotlin.random.Random

/** One pattern grows by one star each round. The seed also reconstructs it after rotation. */
internal data class Constellation(
    val seed: Int,
    val round: Int = 1,
    val matched: Int = 0,
    val stage: Stage = Stage.STUDY
) {
    enum class Stage { STUDY, PLAY, MISSED, WON }

    val stars: List<Int> = Random(seed).let { random ->
        List(round + 2) { random.nextInt(1, 5) }
    }

    fun startRound() = if (stage == Stage.STUDY) copy(stage = Stage.PLAY) else this

    fun choose(star: Int): Constellation {
        if (stage != Stage.PLAY || star !in 1..4) return this
        if (stars[matched] != star) return copy(stage = Stage.MISSED)
        val next = matched + 1
        if (next < stars.size) return copy(matched = next)
        return if (round == ROUNDS) copy(matched = next, stage = Stage.WON)
            else copy(round = round + 1, matched = 0, stage = Stage.STUDY)
    }

    fun review() = if (stage == Stage.WON) this else copy(matched = 0, stage = Stage.STUDY)

    companion object { const val ROUNDS = 5 }
}
