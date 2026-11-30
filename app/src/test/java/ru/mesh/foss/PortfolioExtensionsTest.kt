package ru.mesh.foss

import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.PreviewMockInterceptor
import ru.mesh.foss.data.model.*

class PortfolioExtensionsTest {
    @Test fun filtersKeepPlannedLessonsSeparateFromMedicalAbsences() {
        val visits = listOf(AttendanceDay(date = "2026-11-09", lessons = listOf(
            AttendanceLesson(subjectName = "Алгебра", healthStatus = "SICK"),
            AttendanceLesson(subjectName = "Физика", reasonId = 4),
            AttendanceLesson(subjectName = "Химия", reasonId = 6))))
        assertEquals("Алгебра", AttendanceFilter.EXCUSED.apply(visits).single().lessons.single().subjectName)
        assertEquals("Физика", AttendanceFilter.UNEXCUSED.apply(visits).single().lessons.single().subjectName)
        assertEquals("Химия", AttendanceFilter.PLANNED.apply(visits).single().lessons.single().subjectName)
        val day = AttendanceDay(date = "2026-11-10", notified = true)
        assertEquals(day, AttendanceFilter.PLANNED.apply(listOf(day)).single())
    }

    @Test fun hiddenClubsAreExcludedFromTheDayStrip() {
        val events = listOf(CalendarSlot("2026-11-09T09:00", "PLAN"), CalendarSlot("2026-11-10T10:00","AE"),
            CalendarSlot("2026-11-11T09:30", "ec"), CalendarSlot(null, "PLAN"))
        assertEquals(setOf("2026-11-09"), schoolDays(events, true))
        assertEquals(3, schoolDays(events, false).size)
    }

    @Test fun demoPortfolioAndAvatarOperationsStayWithinEachClient() {
        val client = MeshClient(previewMode = true)
        val person = PreviewMockInterceptor.PREVIEW_PERSON_ID
        val event = client.getPortfolioEvents(person).first()
        val item = client.getPortfolioDetails("event", event.id!!)!!
        val file = item.fileReferences!!.single()
        client.getPortfolioAttachment(person, file.id).use { assertTrue(it.string().startsWith("%PDF-")) }
        assertEquals(3, client.getDiagnosticRank(person).single().independentDiagnosticRating!!.first().ratingClass!!.studentPlace)
        val original = client.uploadAvatar(person, byteArrayOf(1))
        val second = client.uploadAvatar(person, byteArrayOf(2))
        client.setAvatar(person, original.id!!)
        assertEquals(original.id, client.getAvatars(person).single { it.isDefault == true }.id)
        assertTrue(MeshClient(previewMode = true).getAvatars(person).isEmpty())
        client.removeAvatar(person, second.id!!)
        assertEquals(1, client.getAvatars(person).size)
        client.getAvatarImage(original.url!!).use { assertEquals("image/png", it.contentType().toString()) }
    }
}
