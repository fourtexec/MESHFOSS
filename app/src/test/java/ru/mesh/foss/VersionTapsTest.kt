package ru.mesh.foss

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.mesh.foss.core.VersionTaps

class VersionTapsTest {
    @Test fun startsFreshAndRepeatsAfterSevenTaps() {
        var row = VersionTaps()
        assertEquals(0, row.count)
        repeat(2) {
            for (count in 1..6) {
                row = row.next()
                assertEquals(count, row.count)
            }
            row = row.next()
            assertEquals(0, row.count)
        }
    }

    @Test fun aNewVisitHasItsOwnCount() {
        val firstVisit = VersionTaps().next().next()
        assertEquals(0, VersionTaps().count)
        assertEquals(2, firstVisit.count)
    }
}
