package ru.mesh.foss.feature.schedule

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.LessonPhoto

class LessonPhotoProvider : FileProvider()

private fun newCameraFile(context: Context): File {
    val folder = File(context.cacheDir, "lesson_photos").apply { mkdirs() }
    return File.createTempFile("lesson-", ".jpg", folder)
}

private fun storePhoto(context: Context, uri: Uri, client: MeshClient, student: Long, lesson: Long): Pair<Long, LessonPhoto> {
    require(uri.scheme == ContentResolver.SCHEME_CONTENT)
    val resolver = context.contentResolver
    val mime = resolver.getType(uri)?.takeIf { it.startsWith("image/") } ?: throw IOException()
    val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "jpg"
    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }?.substringAfterLast('/')?.substringAfterLast('\\')?.takeIf(String::isNotBlank) ?: "photo.$extension"
    // A picker may report an unknown length. Spool to private storage, keeping large photos out of RAM.
    val file = File.createTempFile("upload-", ".tmp", context.cacheDir)
    try {
        resolver.openInputStream(uri)?.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
            ?: throw IOException()
        return client.storeLessonPhoto(student, lesson, name,
            MultipartBody.Part.createFormData("content", name, file.asRequestBody(mime.toMediaType())), file.length())
    } finally {
        file.delete()
    }
}

@Composable
internal fun LessonPhotoUpload(client: MeshClient, student: Long, lesson: Long, busy: Boolean, onBusy: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var captureFile by rememberSaveable { mutableStateOf<String?>(null) }
    var stored by remember { mutableStateOf<Pair<Long, LessonPhoto>?>(null) }
    var success by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    fun clearCamera() {
        captureFile?.let { File(it).delete() }
        captureFile = null
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            clearCamera()
            selected = uri.toString()
            stored = null
            error = false
            success = false
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = captureFile?.let(::File)
        if (ok && file != null) {
            selected = FileProvider.getUriForFile(context, "${context.packageName}.lessonphotos", file).toString()
            stored = null
            success = false
        } else clearCamera()
    }
    DisposableEffect(Unit) { onDispose { if ((context as? android.app.Activity)?.isChangingConfigurations != true) clearCamera() } }
    Row {
        TextButton(enabled = !busy, onClick = {
            try { picker.launch("image/*") } catch (_: android.content.ActivityNotFoundException) { error = true }
        }) { Text(Words.PhotoFromGallery.text) }
        TextButton(enabled = !busy, onClick = {
            try {
                if (captureFile != null) selected = null
                clearCamera()
                val file = newCameraFile(context)
                captureFile = file.absolutePath
                camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.lessonphotos", file))
                error = false
            } catch (_: Exception) { clearCamera(); error = true }
        }) { Text(Words.PhotoWithCamera.text) }
    }
    selected?.let { selection ->
        Button(enabled = !busy, onClick = {
            onBusy(true)
            error = false
            scope.launch {
                try {
                    val photo = stored ?: withContext(Dispatchers.IO) { storePhoto(context, Uri.parse(selection), client, student, lesson) }
                    stored = photo
                    withContext(Dispatchers.IO) { client.attachLessonPhoto(photo.first, photo.second) }
                    clearCamera()
                    stored = null
                    selected = null
                    success = true
                } catch (cancel: CancellationException) { throw cancel }
                  catch (_: Exception) { error = true }
                finally { onBusy(false) }
            }
        }) { Text(Words.AttachWork.text) }
    }
    if (busy) LinearProgressIndicator()
    if (success) Text(Words.WorkAttached.text)
    if (error) Text(Words.PhotoUploadError.text, color = MaterialTheme.colorScheme.error)
}
