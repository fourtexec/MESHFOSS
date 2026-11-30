package ru.mesh.foss.feature.services

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.AttestationMarkDTO
import ru.mesh.foss.ui.*

@Composable
internal fun CollegeCardScreen(client: MeshClient, student: String) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudyContent({ client.getCollegeCard(student) }) { card ->
            StudyRow(card.number ?: Words.CollegeCard.text, listOf(
                listOfNotNull(card.lastName, card.firstName, card.middleName).joinToString(" "),
                card.school?.name, card.school?.founder, card.specialty, card.educationForm, card.level, card.classLevel,
                listOfNotNull(card.issued, card.validUntil).joinToString(" – "),
                listOfNotNull(card.enrollmentNumber, card.enrollmentDate).joinToString(" · ")))
            var generation by remember { mutableIntStateOf(0) }
            GlassButton(onClick = { generation++ }) { Text(if (generation == 0) "QR" else Words.MoskvenokRefreshQr.text) }
            if (generation > 0) key(generation) {
                StudyContent({ client.getStudentCardQr(student) to System.currentTimeMillis() }) { (qr, receivedAt) ->
                    val expiresAt = remember(qr) { studentQrExpiry(qr, receivedAt) }
                    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(expiresAt) {
                        while (expiresAt != null && now < expiresAt) {
                            delay(1000)
                            now = System.currentTimeMillis()
                        }
                    }
                    if (expiresAt == null || expiresAt > now) {
                        val bitmap = remember(qr.qrCode) {
                            runCatching {
                                val raw = qr.qrCode.orEmpty().substringAfter("base64,")
                                if (raw.length !in 1..400_000) return@runCatching null
                                val bytes = Base64.decode(raw, Base64.DEFAULT)
                                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                                if (options.outWidth !in 1..2048 || options.outHeight !in 1..2048) return@runCatching null
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                            }.getOrNull()
                        }
                        val verify = studyWebLink(qr.qrUrl)
                        if (bitmap != null) Image(bitmap, "QR", Modifier.size(220.dp))
                        else if (verify != null) QrCodeImage(verify, 220.dp, "QR")
                        else Text(Words.NoData.text)
                        verify?.let { link ->
                            val uri = LocalUriHandler.current
                            var failed by remember { mutableStateOf(false) }
                            TextButton(onClick = { failed = runCatching { uri.openUri(link) }.isFailure }) { Text(Words.OpenLink.text) }
                            val context = LocalContext.current
                            TextButton(onClick = {
                                val clip = android.content.ClipData.newPlainText("QR", link)
                                if (android.os.Build.VERSION.SDK_INT >= 24) {
                                    clip.description.extras = android.os.PersistableBundle().apply {
                                        putBoolean("android.content.extra.IS_SENSITIVE", true)
                                    }
                                }
                                context.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(clip)
                            }) { Text(Words.Copy.text) }
                            if (failed) Text(Words.CouldNotOpenLink.text)
                        }
                        if (expiresAt != null) {
                            val seconds = ((expiresAt - now + 999) / 1000).coerceAtLeast(0)
                            Text("%d:%02d".format(seconds / 60, seconds % 60))
                        }
                    } else Text(Words.QrExpiredLabel.text)
                }
            }
        }
        Spacer(Modifier.height(LocalLiquidBottomPadding.current))
    }
}

private enum class GradebookCategory(val title: Words, val forms: List<String>) {
    EXAM(Words.Exam, listOf("EXAM", "TEST")), COURSE(Words.CourseWork, listOf("COURSE_WORK")),
    PRACTICE(Words.Practice, listOf("PRACTICE")), GIA(Words.FinalCertification, listOf("GIA"))
}

@Composable
internal fun GradebookScreen(client: MeshClient, student: String, person: String, school: Long?) {
    var category by remember { mutableStateOf(GradebookCategory.EXAM) }
    var year by remember { mutableStateOf<Int?>(null) }
    if (school != null) StudyExport("gradebook.pdf", "application/pdf", Words.Download.text + " PDF") {
        client.getGradebookPdf(student, person, school)
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        GradebookCategory.entries.forEach {
            GlassFilterChip(it == category, { category = it }, { Text(it.title.text) })
        }
    }
    key(category, year) {
        StudyContent({ client.getGradebook(student, category.forms, year) }) { data ->
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                data.years.orEmpty().forEach { item ->
                    GlassFilterChip(year == item.academicYearId || (year == null && item.isCurrentYear == true),
                        { year = item.academicYearId }, { Text(item.academicYearName ?: Words.CurrentAcademicYear.text) })
                }
            }
            val semesters = data.semesters.orEmpty()
            var semester by remember { mutableIntStateOf(0) }
            if (category != GradebookCategory.GIA && semesters.size > 1) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    semesters.forEachIndexed { index, item ->
                        GlassFilterChip(index == semester, { semester = index }, { Text(item.name ?: (index + 1).toString()) })
                    }
                }
            }
            LazyColumn(contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (category == GradebookCategory.GIA) {
                    val gia = data.gia
                    if (gia?.diploma == null && gia?.giaForms.isNullOrEmpty()) item { Text(Words.NoData.text) }
                    items(gia?.giaForms.orEmpty()) { form ->
                        StudyRow(form.subjectName, listOf(form.theme, form.mark?.display(), form.defenseDate,
                            form.examDate, form.examCommissionChairmanName, form.supervisorName, form.orderDate))
                    }
                    gia?.diploma?.let { diploma -> item { StudyRow(diploma.qualificationName, listOf(
                        diploma.registrationNumber, diploma.commissionDecisionDate, diploma.issueDate)) } }
                } else {
                    val forms = semesters.getOrNull(semester)?.attestationForms.orEmpty()
                    if (forms.all { it.subjects.isNullOrEmpty() }) item { Text(Words.NoData.text) }
                    forms.forEach { form ->
                        item { Text(form.attestationFormName.orEmpty(), style = MaterialTheme.typography.titleMedium) }
                        items(form.subjects.orEmpty()) {
                            StudyRow(it.subjectName, listOf(it.theme, it.mark?.display(), it.date,
                                it.hours?.let { h -> "$h " + Words.CollegeHours.text }, it.teachers.orEmpty().joinToString(", ")))
                        }
                    }
                }
            }
        }
    }
}

private fun AttestationMarkDTO.display(): String = listOfNotNull(value?.toString(), description,
    when (attested) { true -> Words.CreditPassed.text; false -> Words.CreditFailed.text; null -> null },
    Words.AcademicDebt.text.takeIf { academicDebt == true }).joinToString(" · ")
