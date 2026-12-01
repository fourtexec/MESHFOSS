package ru.mesh.foss

import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.data.localClubLessons
import ru.mesh.foss.data.model.LocalClub

class LocalClubTest {
    private val club = LocalClub("club", "Chess", setOf(1, 7), "16:50", "18:20", "101", "Coach")

    @Test fun validatesWeekdaysAndTimeWindow() {
        assertTrue(club.valid)
        assertFalse(club.copy(days = emptySet()).valid)
        assertFalse(club.copy(days = setOf(0, 7)).valid)
        assertFalse(club.copy(title = " ").valid)
        assertFalse(club.copy(start = "16:60").valid)
        assertFalse(club.copy(end = "24:00").valid)
        assertFalse(club.copy(end = club.start).valid)
        assertFalse(club.copy(end = "15:30").valid)
    }

    @Test fun localLessonsRepeatAcrossWeeksAndRetainDetailsWithoutRemoteId() {
        assertTrue(club.occursOn("2026-11-29"))
        assertTrue(club.occursOn("2026-11-30"))
        assertTrue(club.occursOn("2026-12-07"))
        assertFalse(club.occursOn("2026-12-01"))
        val day = localClubLessons(listOf(club, club.copy(id = "paused", enabled = false)), "2026-11-30")
        val item = day.single()
        assertEquals("Chess", item.getString("subject"))
        assertEquals("16:50", item.getString("begin"))
        assertEquals("18:20", item.getString("end"))
        assertEquals("Coach", item.getString("teacher"))
        assertEquals("101", item.getString("room"))
        assertFalse(item.has("lessonId"))
    }
}
