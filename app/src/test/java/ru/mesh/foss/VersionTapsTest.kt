package ru.mesh.foss

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.mesh.foss.core.VersionTaps

class VersionTapsTest {
    @Test fun triggersOnceOnTheSeventhTap() {
        val taps = VersionTaps()
        for (i in 0 until 6) assertFalse(taps.tap(i * 700L))
        assertTrue(taps.tap(4200L))
        assertFalse(taps.tap(4210L))
    }

    @Test fun pausesAndBackwardsTimestampsStartANewSequence() {
        for (restart in listOf(1601L, 400L)) {
            val taps = VersionTaps()
            for (i in 0 until 6) assertFalse(taps.tap(400L + i * 100L))
            for (i in 0 until 6) assertFalse(taps.tap(restart + i * 100L))
            assertTrue(taps.tap(restart + 600L))
        }
    }
}
