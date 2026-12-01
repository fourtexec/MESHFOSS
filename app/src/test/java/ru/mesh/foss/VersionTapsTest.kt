package ru.mesh.foss

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.mesh.foss.core.VersionTaps

class VersionTapsTest {
    @Test fun theSeventhTapKeepsTheViewOpenUntilClosed() {
        var row = VersionTaps()
        for (count in 0..6) {
            assertFalse(row.opened)
            assertEquals(count, row.count)
            row = row.next()
        }
        assertTrue(row.opened)
        assertEquals(7, row.count)
        assertEquals(row, row.next())
    }

    @Test fun aNewVisitHasItsOwnCount() {
        val firstVisit = VersionTaps().next().next()
        assertEquals(0, VersionTaps().count)
        assertEquals(2, firstVisit.count)
    }
}
