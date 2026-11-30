package ru.mesh.foss

import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.core.MarkAlertOptions
import ru.mesh.foss.core.MarkChanges
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.DiaryEvent

class MarkChangesTest {
    private fun event(id: String?, type: String) = DiaryEvent(type, "2026-11-30", "Demo",
        null, "5", null, null, null, null, id)

    @Test fun ignoresBaselineDuplicatesAndUnrelatedEvents() {
        val first = event(null, "create_mark")
        val initial = MarkChanges.from(listOf(first), null)
        assertEquals(0, initial.count)
        assertTrue(initial.seen.single().matches(Regex("[a-f0-9]{64}")))
        val second = event("two", "update_mark")
        val new = MarkChanges.from(listOf(first, second, second, event("hw", "create_homework")), initial.seen)
        assertEquals(1, new.count)
        assertEquals(2, new.seen.size)
        assertEquals(0, MarkChanges.from(listOf(first, second), new.seen).count)
        assertEquals(1, MarkChanges.from(listOf(second), emptyList()).count)
    }

    @Test fun filteredItemsStaySeenWhenPreferencesChange() {
        val e = event("filtered", "create_mark")
        val options = MarkAlertOptions(values = setOf(2))
        val update = MarkChanges.from(listOf(e), emptyList(), options)
        assertEquals(0, update.count)
        assertEquals(0, MarkChanges.from(listOf(e), update.seen).count)
        assertFalse(options.copy(values = setOf(5), points = false).notifyEvent(e.copy(point = true)))
        assertFalse(options.copy(newGrade = false, values = setOf(5)).notifyEvent(e))
        assertTrue(options.quietAt(22))
        assertTrue(options.quietAt(7))
        assertFalse(options.quietAt(8))
        assertFalse(options.copy(quiet = false).quietAt(23))
    }

    @Test fun finalGradeChangesCompareCurrentPeriodSnapshots() {
        val initial = MarkChanges.finals(listOf("test/spring/4"), null)
        assertEquals(0, initial.count)
        val amended = MarkChanges.finals(listOf("test/spring/5"), initial.seen)
        assertEquals(1, amended.count)
        assertEquals(1, MarkChanges.finals(listOf("test/spring/4"), amended.seen).count)
        assertEquals(0, MarkChanges.finals(listOf("test/spring/5"), amended.seen).count)
    }

    @Test fun previewProvidesSelfAndTeacherResultsForTheQuestionTemplate() {
        val client = MeshClient(previewMode = true)
        val period = client.getSkillsPeriods("demo", null).periods!!.single().periodId
        val teacher = client.getSkillsTeachers("demo", null, period).single()
        val question = client.getSkillsQuestions(null, 7).questionGroups!!.single().questions!!.single()
        val self = client.getSelfSurvey("demo", null, period, teacher.organizationId)
        val other = client.getTeacherSurvey("demo", null, period, teacher.organizationId, teacher.staffId)
        assertEquals(question.questionId, self!!.studentResults!!.single().questions!!.single().questionId)
        assertEquals("Часто", other!!.teacherResults!!.single().questions!!.single().answer)
    }
}
