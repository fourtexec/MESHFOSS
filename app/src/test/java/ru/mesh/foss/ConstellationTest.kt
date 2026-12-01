package ru.mesh.foss

import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.core.Constellation
import ru.mesh.foss.core.Constellation.Stage

class ConstellationTest {
    @Test fun patternsGrowAndTheLastRoundEndsTheGame() {
        var game = Constellation(32)
        var previous = emptyList<Int>()
        for (round in 1..Constellation.ROUNDS) {
            assertEquals(round, game.round)
            assertEquals(round + 2, game.stars.size)
            assertEquals(previous, game.stars.take(previous.size))
            assertEquals(Stage.STUDY, game.stage)
            previous = game.stars
            game = game.startRound()
            previous.forEach { game = game.choose(it) }
        }
        assertEquals(Stage.WON, game.stage)
        assertEquals(game, game.choose(1))
    }

    @Test fun missedStarCanBeReviewedAndReplayResetsTheInput() {
        val initial = Constellation(11)
        val playing = initial.startRound()
        assertEquals(initial, initial.choose(1))
        assertEquals(playing, playing.choose(0))
        val first = playing.choose(playing.stars.first())
        assertEquals(1, first.matched)
        assertEquals(first.stars, first.copy().stars)
        val missed = first.choose(first.stars[1] % 4 + 1)
        assertEquals(Stage.MISSED, missed.stage)
        assertEquals(initial, missed.review())
    }
}
