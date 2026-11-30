package ru.mesh.foss

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.PreviewMockInterceptor
import ru.mesh.foss.data.schoolStorageUrl

class DiarySimulationTest {
    @Test fun forecastHonoursSchoolThresholdAndExclusions() {
        val marks = listOf(SimulatedGrade(5.0, 3.0), SimulatedGrade(3.0, 1.0), SimulatedGrade(2.0, 10.0, included = false))
        val sim = GradeSimulation(marks, true)
        assertEquals(4.5, sim.average!!, 0.0)
        assertEquals(4, sim.predicted(GradeThresholds()))
        assertEquals(5, sim.predicted(GradeThresholds(five = 4.5)))
        assertEquals(4.0, GradeSimulation(marks, false).average!!, 0.0)
        assertEquals(1, sim.needed(4.6, 5, 1))
        assertNull(sim.needed(4.6, 4, 3))
        assertEquals(2, sim.margin(3.6, 2, 1))
        assertEquals(1, sim.margin(3.6, 2, 2))
        assertEquals(0, sim.margin(4.5, 3, 1))
        assertEquals(1, GradeSimulation(emptyList(), true).needed(5.0, 5, 1))
        assertNull(GradeSimulation(emptyList(), true).predicted(GradeThresholds()))
    }

    @Test fun schoolDatesAndSavedSelectionOverrideDefaultCalendar() {
        val real = DiaryPeriod("I четверть", "2026-09-07", "2026-10-27")
        val terms = DiaryTermMode.QUARTERS.periods(emptyList(), listOf(real), "2026-09-18")
        assertEquals(listOf(real), terms)
        assertEquals(real, selectedDiaryPeriod(terms, null, "2026-09-18"))
        assertEquals(real, selectedDiaryPeriod(terms, real.key, "2026-12-01"))
        assertNull(selectedDiaryPeriod(terms, "all", "2026-09-18"))
        val semesters = DiaryTermMode.AUTO.periods(emptyList(), emptyList(), "2027-01-15", 11)
        assertEquals(2, semesters.size)
        assertEquals("2026-09-01", semesters.first().from)
        assertEquals("2027-05-31", semesters.last().to)
        assertEquals(6, DiaryTermMode.MODULES.periods(emptyList(), emptyList(), "2026-10-15").size)
    }

    @Test fun hidingCompletedCombinesWithDateOrDigitalFilters() {
        val day = "2026-10-11"
        assertTrue(HomeworkFilter.DIGITAL.matches(day, day, day, false, true, true))
        assertFalse(HomeworkFilter.DIGITAL.matches(day, day, day, true, true, true))
        assertFalse(HomeworkFilter.DUE.matches(day, day, day, true, false, true))
        assertTrue(HomeworkFilter.DUE.matches(day, day, day, true, false, false))
    }

    @Test fun homeworkDeadlinesRetainTimeAndAttestationRetainsLetters() {
        val homework = MeshCore.normalizeHomework(JSONObject("""{"date_prepared_for":"2026-10-11","deadline":"2026-10-11T15:45:00"}"""))
        assertEquals("2026-10-11", homework.getString("dueDate"))
        assertEquals("2026-10-11T15:45:00", homework.getString("dueAt"))
        val data = JSONArray("""[{"fixed_value":"А","year_mark":"ОСВ","periods":[{"value":"4.5","fixed_value":"З"}]}]""")
        val subject = MeshCore.normalizeSubjectMarks(data).getJSONObject(0)
        assertEquals("А", subject.getString("fixedMark"))
        assertEquals("ОСВ", subject.getString("yearMarkText"))
        assertEquals("З", subject.getJSONArray("periods").getJSONObject(0).getString("fixedMark"))
    }

    @Test fun lessonWorkUsesTheScheduledOccurrenceInsteadOfTheCurriculumLesson() {
        val schedule = JSONObject("""{"payload":[{"begin_time":"08:30","subject_name":"Алгебра","lesson_id":1,"schedule_item_id":9}]}""")
        assertEquals("9", MeshCore.normalizeSchedule(schedule, "2026-10-11").getJSONObject(0).getString("lessonId"))
    }

    @Test fun storageReceivesOnlyAnHttpsSchoolDestination() {
        assertEquals("https://school.mos.ru/files", schoolStorageUrl("https://school.mos.ru/files"))
        listOf("https://mos.ru.example/files", "https://mos.ru@outside.ru/files", "http://school.mos.ru/files",
            "https://user@school.mos.ru/files", "https://school.mos.ru:8443/files").forEach { assertNull(schoolStorageUrl(it)) }
    }

    @Test fun demoCoversSchoolThresholdsLessonDistributionAndOrdinaryPhotos() {
        val student = PreviewMockInterceptor.PREVIEW_STUDENT_ID
        val person = PreviewMockInterceptor.PREVIEW_PERSON_ID
        val client = MeshClient(baseUrl = MeshCore.HOST, token = PreviewMockInterceptor.PREVIEW_TOKEN,
            profileId = student, previewMode = true)
        assertEquals(4.75, client.getRoundingLimits(student).five!!, 0.0)
        val mark = client.getLesson(1, student, person, "PLAN").marks!!.single()
        assertEquals(26, client.getMarkDetail(mark.id!!, person).classResults?.totalStudents)
        val part = MultipartBody.Part.createFormData("content", "demo.jpeg", byteArrayOf(1).toRequestBody("image/jpeg".toMediaType()))
        val (work, photo) = client.storeLessonPhoto(student.toLong(), 1, "demo.jpeg", part, 1L)
        assertEquals(901L, work)
        assertEquals("preview-photo", photo.uuid)
        client.attachLessonPhoto(work, photo)
    }
}
