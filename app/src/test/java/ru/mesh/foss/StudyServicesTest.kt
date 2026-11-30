package ru.mesh.foss

import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.PreviewMockInterceptor
import ru.mesh.foss.data.model.*

class StudyServicesTest {
    @Test fun illnessBridgesWeekendsAndExemptionsStaySeparate() {
        fun sick(date: String) = MedicalRecord("SICK", date, "demo")
        val intervals = medicalIntervals(listOf(sick("2026-03-30"), sick("2026-03-27"),
            sick("2026-03-27"), sick("2026-04-03"), sick("2026-02-30"),
            MedicalRecord("EXEMPT", "2026-03-30", "demo")))
        assertTrue(MedicalInterval("SICK", "2026-03-27", "2026-03-30") in intervals)
        assertTrue(MedicalInterval("SICK", "2026-04-03", "2026-04-03") in intervals)
        assertTrue(MedicalInterval("EXEMPT", "2026-03-30", "2026-03-30") in intervals)
        assertEquals(3, intervals.size)
    }

    @Test fun cardQrUsesEarliestDeadlineAndOnlyOpensWebLinks() {
        val qr = StudentCardQrDTO(ttlSeconds = 20, expiresAt = "1970-01-01T00:00:12Z")
        assertEquals(12000L, studentQrExpiry(qr, 1000L))
        assertEquals(11000L, studentQrExpiry(qr.copy(ttlSeconds = 10), 1000L))
        assertNull(studyWebLink("javascript:alert(1)"))
        assertNull(studyWebLink("https://token@school.mos.ru/"))
        assertEquals("https://school.mos.ru/", studyWebLink("https://school.mos.ru/"))
    }

    @Test fun catalogAndMenuSupportDifferentResponseShapes() {
        val level = """{"levelName":"ОГЭ","exam":[{"examId":7,"examName":"Физика"}]}"""
        for (data in listOf(level, "[$level]")) {
            assertEquals(7L, Gson().fromJson(data, ExamCatalog::class.java).levels.single().exam!!.single().examId)
        }
        val dish = """{"title":"Яблоко","price":3550}"""
        val wrapped = """{"payload":[{"addresses":[{"items":[{"dish":$dish}]}]}]}"""
        for (data in listOf("[$dish]", wrapped)) {
            val item = Gson().fromJson(data, BuffetMenu::class.java).dishes.single()
            assertEquals("Яблоко", item.name)
            assertEquals(3550L, item.price)
        }
    }

    @Test fun collegeAndExamFlowsUsePreviewContracts() {
        val client = MeshClient(previewMode = true)
        val student = PreviewMockInterceptor.PREVIEW_STUDENT_ID
        val person = PreviewMockInterceptor.PREVIEW_PERSON_ID
        assertTrue(client.getStudentCardQr(student).ttlSeconds!! > 0)
        val past = client.getGradebook(student, listOf("EXAM", "TEST"), 1)
        assertEquals(4, past.semesters!!.first().attestationForms!!.first().subjects!!.single().mark!!.value)
        client.getGradebookPdf(student, person, 1234).use { assertTrue(it.string().startsWith("%PDF-1.4")) }
        val exam = client.getExamCatalog().single().exam!!.single()
        val task = client.getExamSubject(exam.examId).tasks!!.single()
        val book = client.getExamMaterials(exam.examId, task.effectiveId).workbookMaterial!!
        assertNotNull(studyWebLink(client.getExamPreview(book.type!!, book.effectiveId).url))
        assertEquals("Яблоко", client.getBuffet(person, "2026-11-30").single().name)
        assertEquals(3550L, client.getMealHistory(person, "2026-11-01", "2026-11-30").single().price)
    }
}
