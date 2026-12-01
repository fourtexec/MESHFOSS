package ru.mesh.foss

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.PreviewMockInterceptor

class MarksPeriodParityTest {
    private val winter = DiaryPeriod("II", "2026-11-01", "2026-12-30")

    @Test fun mergeKeepsTheLessonDateAdditionalWorkAndServerSubjectAverage() {
        val summaries = JSONArray("""[{"subject_id":11,"subject_name":"Алгебра",
            "periods":[{"title":"II","start":"01.11.2026","end":"30.12.2026","value":"4,62","fixed_value":"5","marks":[
                {"id":10,"value":3,"date":"2026-11-10","control_form_name":"Практикум"},
                {"id":12,"value":2,"date":"2026-10-12"},{"id":13,"value":5}]}],
            "marks":[{"id":11,"value":5,"date":"2026-11-23"}]}]""")
        val details = JSONArray("""[{"id":10,"subject_id":11,"value":"4*","weight":2,
            "date":"2026-11-10","created_at":"2027-01-03","comment":"Исправлено"},
            {"id":14,"subject_id":11,"value":5,"date":"2026-12-01"},
            {"id":21,"subject_id":12,"subject_name":"Физика","value":4,"date":"2026-11-07"}]""")
        val subjects = MeshCore.normalizeSubjectMarks(summaries, details)
        assertEquals(2, subjects.length())
        val subject = subjects.getJSONObject(0)
        val rows = subject.marksFor(winter)
        assertEquals(setOf("10","11","13","14"), rows.map { it.getString("id") }.toSet())
        assertEquals(4, rows.size)
        val amended = rows.single { it.getString("id") == "10" }
        assertEquals("2026-11-10", amended.getString("date"))
        assertEquals("Исправлено", amended.getString("comment"))
        assertEquals("Практикум", amended.getString("controlForm"))
        assertEquals("11", amended.getString("subjectId"))
        assertEquals(4.6, rows.diaryAverage(true)!!, 1e-8)
        assertEquals(4.62, subject.reportedPeriodAverage(winter)!!, 1e-8)
        assertNull(subject.reportedPeriodAverage(winter.copy(from = "2025-11-01", to = "2025-12-30")))
        assertEquals("Физика", subjects.getJSONObject(1).getString("subjectName"))
    }

    @Test fun duplicateAnonymousAssignmentsRetainMaximumMultiplicityAcrossRepresentations() {
        fun copy() = MeshCore.normalizeMark(JSONObject("""{"value":5,"weight":1,"date":"2026-11-07","control_form_name":"Ответ"}"""))
        val source = listOf(copy(), copy())
        val merged = mergeMarkSources(source, listOf(copy(), copy(), copy()))
        assertEquals(3, merged.size)
        assertEquals(3, mergeMarkSources(merged, source).size)
    }

    @Test fun currentPeriodShortFormKeepsNumericAverageSeparateFromAttestation() {
        val subject = MeshCore.normalizeSubjectMarks(JSONArray("""[{"subject_id":3,"period":"II","start":"01.11.2026",
            "end":"30.12.2026","average":"4.37","fixed_value":"З","marks":[{"id":1,"value":"З"}]}]""")).getJSONObject(0)
        assertEquals(4.37, subject.reportedPeriodAverage(winter)!!, 1e-8)
        assertEquals("З", subject.matchingPeriod(winter)?.getString("fixedMark"))
        assertNull(subject.marksFor(winter).diaryAverage(true))
        assertNull(subject.reportedPeriodAverage(null))
    }

    @Test fun overallAverageWeightsSubjectsEquallyAndExcludesNonNumericAndOpenPoints() {
        fun mark(subject: String, value: Any, weight: Double = 1.0) =
            JSONObject().put("subjectId", subject).put("value", value).put("weight", weight)
        val marks = listOf(mark("a", 5, 3.0), mark("a", 3), mark("b", 3), mark("c", JSONObject.NULL), mark("d", 0))
        assertEquals(3.75, diaryGpa(marks, true)!!, 1e-8)
        assertEquals(3.5, diaryGpa(marks, false)!!, 1e-8)
        assertNull(diaryGpa(listOf(mark("a", "ОСВ")), true))
    }

    @Test fun correctionDeadlineIncludesItsLastDayAndKeepsCorrectedMarks() {
        val open = markPoint(".", false, null, "2026-11-01", "2026-11-15")
        assertEquals("2026-11-15", open.deadline)
        assertEquals(PointStatus.OPEN, open.status)
        assertNull(open.grade)
        val expired = markPoint(".", true, open.deadline, null, "2026-11-16")
        assertEquals(PointStatus.EXPIRED, expired.status)
        assertEquals(2.0, expired.grade!!, 0.0)
        assertEquals(PointStatus.CORRECTED, markPoint("4*", true, open.deadline, null, "2026-11-16").status)
        assertEquals(PointStatus.CORRECTED, markPoint("5", false, null, null, "2026-11-16", previouslyPoint = true).status)
    }

    @Test fun schoolPeriodDatesWithoutAYearStayWithinTheSchoolYear() {
        assertEquals("2026-09-01", diaryPeriodDay("1.9", 2026))
        assertEquals("2027-01-11", diaryPeriodDay("11.01", 2026))
        assertEquals("2028-02-29", diaryPeriodDay("29.02.2028", 2026))
        assertNull(diaryPeriodDay("31.02", 2026))
        assertNull(diaryPeriodDay("нет данных", 2026))
    }

    @Test fun vacationsKeepPreviousTermAndManualChoiceWins() {
        val autumn = DiaryPeriod("I", "2026-09-01", "2026-10-23")
        assertEquals(autumn, selectedDiaryPeriod(listOf(winter, autumn), "current", "2026-10-28"))
        assertEquals(winter, selectedDiaryPeriod(listOf(autumn, winter), winter.key, "2026-10-28"))
        assertNull(selectedDiaryPeriod(listOf(autumn, winter), "all", "2026-10-28"))
    }

    @Test fun realClientCombinesDemoAnnualMarksWithSubjectPeriods() {
        val student = PreviewMockInterceptor.PREVIEW_STUDENT_ID
        val client = MeshClient(baseUrl = MeshCore.HOST, token = PreviewMockInterceptor.PREVIEW_TOKEN, profileId = student, previewMode = true)
        val subjects = client.getSubjectMarksDetailed(student)
        val algebra = (0 until subjects.length()).map(subjects::getJSONObject).single { it.getString("subjectName") == "Алгебра" }
        val grades = algebra.marksFor(null)
        assertTrue(grades.any { it.getString("controlForm") == "Практикум" })
        assertTrue(grades.any { it.getString("id") == "903" && it.getString("controlForm") == "Контрольная работа" })
    }
}
