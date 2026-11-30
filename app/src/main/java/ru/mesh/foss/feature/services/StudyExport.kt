package ru.mesh.foss.feature.services

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*
import ru.mesh.foss.core.Words
import java.io.File

@Composable
internal fun StudyExport(fileName: String, mime: String, label: String, fetch: () -> okhttp3.ResponseBody) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mime)) { target ->
        if (target != null) scope.launch {
            saving = true
            status = null
            try {
                withContext(Dispatchers.IO) {
                    val temp = File.createTempFile("mesh-export-", ".tmp", context.cacheDir)
                    try {
                        fetch().use { body ->
                            body.byteStream().use { input -> temp.outputStream().use { output -> input.copyTo(output) } }
                        }
                        check(temp.length() > 0)
                        if (mime == "application/pdf") {
                            val signature = ByteArray(5)
                            java.io.DataInputStream(temp.inputStream()).use { it.readFully(signature) }
                            check(signature.contentEquals("%PDF-".toByteArray(Charsets.US_ASCII)))
                        }
                        ensureActive()
                        requireNotNull(context.contentResolver.openOutputStream(target, "wt")).use { output ->
                            temp.inputStream().use { it.copyTo(output) }
                        }
                    } finally { temp.delete() }
                }
                status = Words.DocumentSaved.text
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { status = Words.CouldNotOpenFile.text }
            finally { saving = false }
        }
    }
    TextButton(enabled = !saving, onClick = { picker.launch(fileName) }) { Text(label) }
    status?.let { Text(it) }
}
