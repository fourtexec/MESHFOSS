package ru.mesh.foss

import com.google.gson.GsonBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.mesh.foss.data.model.MarkDetail

class MarkModelsTest {

    private val gson = GsonBuilder().create()

    @Test
    fun `mark detail is parsed with history and files`() {
        val raw = """
            {
              "id": 101,
              "value": "4",
              "weight": 2.0,
              "subject_name": "Алгебра",
              "control_form_name": "Контрольная работа",
              "date": "2026-11-20",
              "created_at": "2026-11-20T12:00:00Z",
              "comment": "Молодец",
              "teacher": {"last_name": "Иванова", "first_name": "Анна"},
              "activity": {"lesson_topic": "Неравенства"},
              "history": [
                {"change_date": "2026-11-21T09:00:00Z", "before": {"value": "3"}, "after": {"value": "4"}}
              ],
              "result_files": [{"id": 1, "type": "scan", "file_url": "https://example.com/a.pdf"}],
              "student_work_result_files": [{"id": 2, "file_url": "https://example.com/b.pdf"}]
            }
        """.trimIndent()
        val detail = gson.fromJson(raw, MarkDetail::class.java)

        assertEquals("4", detail.value)
        assertEquals(2.0, detail.weight!!, 0.001)
        assertEquals("Алгебра", detail.subjectName)
        assertEquals("Неравенства", detail.activity?.lessonTopic)
        assertEquals("Иванова", detail.teacher?.lastName)
        assertEquals(1, detail.history?.size)
        assertEquals("3", detail.history?.first()?.before?.value)
        assertEquals("4", detail.history?.first()?.after?.value)
        assertEquals("https://example.com/a.pdf", detail.resultFiles?.first()?.fileUrl)
        assertEquals("https://example.com/b.pdf", detail.studentWorkResultFiles?.first()?.fileUrl)
    }

    @Test
    fun `optional fields stay null when absent`() {
        val detail = gson.fromJson("""{"id": 1, "value": "5"}""", MarkDetail::class.java)
        assertEquals("5", detail.value)
        assertNull(detail.history)
        assertNull(detail.resultFiles)
        assertNull(detail.teacher)
        assertNull(detail.comment)
    }
}
