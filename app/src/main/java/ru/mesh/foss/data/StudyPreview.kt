package ru.mesh.foss.data

/** The preview uses the same Retrofit contracts as a signed-in session. */
internal fun studyPreview(path: String, params: Map<String, String>): Any? = when (path) {
    "/api/eventcalendar/v1/api/events" -> mapOf("response" to (0..4).map {
        mapOf("start_at" to ru.mesh.foss.core.MeshCore.addDays(params["begin_date"].orEmpty(), it) + "T09:00:00",
            "source" to if (it == 4) "AE" else "PLAN")
    })
    "/preview/avatar.png" -> byteArrayOf(-119, 80, 78, 71, 13, 10, 26, 10, 0, 0, 0, 13, 73, 72, 68, 82, 0, 0, 0, 16, 0, 0, 0, 16, 8, 2, 0, 0, 0, -112, -111, 104, 54, 0, 0, 0, 22, 73, 68, 65, 84, 120, -100, 99, 112, -117, 95, 74, 18, 98, 24, -43, 48, -86, 97, -8, 106, 0, 0, 17, -89, 74, 16, -115, -114, -79, 84, 0, 0, 0, 0, 73, 69, 78, 68, -82, 66, 96, -126)
    "/api/portfolio/app/attachment" -> demoGradebookPdf()
    "/api/portfolio/app/persons/" + PreviewMockInterceptor.PREVIEW_PERSON_ID + "/diagnostic/independent-rating" ->
        mapOf("data" to listOf(mapOf("learningYear" to "2026/27", "independentDiagnosticRating" to listOf(
            mapOf("subject" to "Математика", "ratingClass" to mapOf("studentPlace" to 3, "studentResult" to 92))))))
    "/api/profeducation/family/mobile/v1/student-card/qr" -> mapOf(
        "qr_url" to "https://school.mos.ru/", "ttl_seconds" to 60)
    "/api/profeducation/family/mobile/v1/attestation" -> {
        val form = params["attestation_forms"] ?: "EXAM"
        val year = params["academic_year_id"]?.toIntOrNull() ?: 2
        val grade = mapOf("subject_name" to "Информатика", "mark" to mapOf("value" to if (year == 1) 4 else 5))
        mapOf(
            "years" to listOf(mapOf("academic_year_id" to 2, "academic_year_name" to "2026/27", "is_current_year" to true),
                mapOf("academic_year_id" to 1, "academic_year_name" to "2025/26")),
            "semesters" to (1..2).map { semester -> mapOf("name" to "$semester семестр",
                "attestation_forms" to listOf(mapOf("attestation_form_name" to form, "subjects" to listOf(grade)))) },
            "gia" to mapOf("gia_forms" to listOf(grade), "diploma" to mapOf("qualification_name" to "Программист")))
    }
    "/api/profeducation/family/mobile/v1/attestation/file" -> demoGradebookPdf()
    "/api/nsicache/v1/egeoge" -> listOf(mapOf("levelName" to "ОГЭ", "exam" to listOf(
        mapOf("examId" to 21, "examName" to "Математика"))))
    "/egeoge/21.json" -> mapOf("examName" to "Математика", "tasks" to listOf(
        mapOf("taskId" to 3, "title" to "Треугольники")))
    "/egeoge/21/3.json" -> mapOf("title" to "Треугольники", "workbookMaterial" to mapOf(
        "materialId" to 12, "type" to "test", "title" to "Площадь треугольника"))
    "/api/exam/v1/rest/secure/challenge/stateexam/test/12/preview" -> mapOf("url" to "https://uchebnik.mos.ru/")
    "/api/food/meals/v3/menu/buffet", "/api/meals/v2/menu/buffet" -> mapOf("payload" to listOf(
        mapOf("addresses" to listOf(mapOf("items" to listOf(mapOf("dish" to mapOf(
            "name" to "Яблоко", "categoryName" to "Фрукты", "price" to 3550))))))))
    else -> if (path.startsWith("/api/portfolio/app/portfolio/v2/items/")) mapOf("data" to mapOf(
        "description" to "Учебное мероприятие", "organizators" to "Школа", "fileReferences" to listOf(
            mapOf("id" to 9, "name" to "certificate.pdf")))) else null
}

private fun demoGradebookPdf(): ByteArray {
    val stream = "BT /F1 16 Tf 60 720 Td (MESHFOSS - demo gradebook) Tj ET\n"
    val objects = listOf(
        "<< /Type /Catalog /Pages 2 0 R >>", "<< /Type /Pages /Count 1 /Kids [3 0 R] >>",
        "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
        "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>", "<< /Length ${stream.length} >>\nstream\n${stream}endstream")
    val pdf = StringBuilder("%PDF-1.4\n")
    val offsets = objects.mapIndexed { i, obj ->
        val start = pdf.length
        pdf.append("${i + 1} 0 obj\n$obj\nendobj\n")
        start
    }
    val xref = pdf.length
    pdf.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
    offsets.forEach { pdf.append(it.toString().padStart(10, '0')).append(" 00000 n \n") }
    pdf.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
    return pdf.toString().toByteArray(Charsets.US_ASCII)
}
