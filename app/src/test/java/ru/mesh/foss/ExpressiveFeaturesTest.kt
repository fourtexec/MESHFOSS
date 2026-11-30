package ru.mesh.foss

import com.google.gson.Gson
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.PreviewMockInterceptor
import ru.mesh.foss.data.model.DiaryFeed

class ExpressiveFeaturesTest {
    @Test fun weightedTargetUsesUnroundedAverageAndUnitWeight() {
        assertEquals(6, fivesNeeded(listOf(3.0 to 2.0), 4.5))
        assertEquals(0, fivesNeeded(listOf(5.0 to 2.0), 5.0))
        assertNull(fivesNeeded(listOf(4.0 to 1.0), 5.0))
        assertNull(fivesNeeded(emptyList(), 4.0))
    }

    @Test fun pointsRespectDeadlineAndCorrectedMarksCountImmediately() {
        assertNull(effectiveGrade(".", true, "2026-12-01", "2026-12-01"))
        assertEquals(2.0, effectiveGrade(".", true, "2026-12-01", "2026-12-02")!!, 0.0)
        assertEquals(4.0, effectiveGrade("4*", true, "2026-12-10", "2026-12-02")!!, 0.0)
        assertNull(effectiveGrade("З", false, null, "2026-12-02"))
    }

    @Test fun finalGradesPreserveTextForPeriodAndYear() {
        val subject = MeshCore.normalizeFinalMarks(JSONObject("""{"subjects":[{"year_mark":"З","periods":[{"final_mark":"ОСВ"}]}]}""")).getJSONObject(0)
        assertEquals("З", subject.getString("yearMarkText"))
        val period = subject.getJSONArray("periods").getJSONObject(0)
        assertEquals("ОСВ", period.getString("markText"))
        assertTrue(period.isNull("value"))
    }

    @Test fun homeworkViewsUseTheCorrectDateAndCompletion() {
        fun matches(filter: HomeworkFilter, done: Boolean = false) =
            filter.matches("2026-12-03", "2026-12-03", "2026-12-01", done, true)
        assertTrue(matches(HomeworkFilter.DUE))
        assertFalse(matches(HomeworkFilter.ASSIGNED))
        assertTrue(matches(HomeworkFilter.ALL, true))
        assertFalse(matches(HomeworkFilter.UNFINISHED, true))
        assertTrue(matches(HomeworkFilter.DIGITAL))
    }

    @Test fun eventFeedAcceptsAllSupportedResponseShapes() {
        val events = """[{"event_type":"create_mark","new_mark_value":"5"}]"""
        for (body in listOf(events, """{"items":$events}""", """{"payload":$events}""")) {
            assertEquals("5", Gson().fromJson(body, DiaryFeed::class.java).items.single().newMark)
        }
    }

    @Test fun schoolServicesCanBeReadInPreviewWithoutNetwork() {
        val student = PreviewMockInterceptor.PREVIEW_STUDENT_ID
        val person = PreviewMockInterceptor.PREVIEW_PERSON_ID
        val client = MeshClient(previewMode = true)
        assertEquals("Алгебра", client.getEvents(student).single().subject)
        assertTrue(client.getVacations(student).single().vacation == true)
        assertEquals("EXEMPT", client.getMedicalRecords(student, person, MeshCore.today()).single().type)
        assertEquals("5", client.getExams(person).single().grade)
        assertTrue(client.findClubs("").isNotEmpty())
        assertEquals("Звезда", client.getGifts().single().title)
        assertEquals("DEMO", client.getCollegeCard(student).number)
        assertEquals("Повторение", client.getLesson(1, student, person, "PLAN").details?.title)
    }
}
