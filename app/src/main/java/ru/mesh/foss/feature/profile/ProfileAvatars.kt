package ru.mesh.foss.feature.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import ru.mesh.foss.core.*
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.model.ProfileAvatar
import ru.mesh.foss.feature.services.StudyContent
import java.io.ByteArrayOutputStream
import java.io.InputStream

@Composable
internal fun ProfileAvatars(client: MeshClient, person: String) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = !open }) { Text(Words.ProfilePhoto.text) }
    if (!open) return
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    var deletion by remember { mutableStateOf<ProfileAvatar?>(null) }

    fun edit(action: () -> Unit) {
        if (busy) return
        busy = true
        failure = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) { action() }
                refresh++
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { failure = MeshCore.describeError(e) }
            finally { busy = false }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) edit {
            val image = requireNotNull(context.contentResolver.openInputStream(uri)).use { decodePhoto(it, 1024) }
            val jpeg = ByteArrayOutputStream().use { bytes ->
                try { check(image.compress(Bitmap.CompressFormat.JPEG, 90, bytes)) }
                finally { image.recycle() }
                bytes.toByteArray()
            }
            client.uploadAvatar(person, jpeg)
        }
    }

    key(refresh) {
        StudyContent({ client.getAvatars(person) }) { avatars ->
            if (avatars.isEmpty()) Text(Words.NoData.text)
            avatars.sortedByDescending { it.isDefault == true }.forEach { avatar ->
                key(avatar.id) {
                    avatar.url?.let { url ->
                        StudyContent({ client.getAvatarImage(url).use { decodePhoto(it.byteStream(), 256).asImageBitmap() } }) { image ->
                            Image(image, Words.ProfilePhoto.text, Modifier.size(86.dp))
                        }
                    }
                    Row {
                        if (avatar.isDefault == true) Text(Words.DefaultPhoto.text)
                        val id = avatar.id
                        if (id != null && id > 0) {
                            if (avatar.isDefault != true) TextButton(enabled = !busy, onClick = {
                                edit { client.setAvatar(person, id) }
                            }) { Text(Words.UsePhoto.text) }
                            TextButton(enabled = !busy, onClick = { deletion = avatar }) { Text(Words.DeletePhoto.text) }
                        }
                    }
                }
            }
        }
    }
    TextButton(enabled = !busy, onClick = { picker.launch("image/*") }) { Text(Words.UploadPhoto.text) }
    failure?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    deletion?.id?.let { id ->
        AlertDialog(onDismissRequest = { deletion = null }, title = { Text(Words.DeletePhoto.text + "?") },
            confirmButton = { TextButton(onClick = { deletion = null; edit { client.removeAvatar(person, id) } }) {
                Text(Words.DeletePhoto.text)
            } }, dismissButton = { TextButton(onClick = { deletion = null }) { Text(Words.Cancel.text) } })
    }
}

private fun decodePhoto(source: InputStream, edge: Int): Bitmap {
    val data = ByteArrayOutputStream().use { output ->
        val buffer = ByteArray(8192)
        while (true) {
            val count = source.read(buffer)
            if (count < 0) break
            require(output.size() + count <= 10 * 1024 * 1024) { Words.PhotoTooLarge.text }
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    }
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(data, 0, data.size, options)
    require(options.outWidth in 1..32768 && options.outHeight in 1..32768) { Words.CouldNotOpenFile.text }
    options.inJustDecodeBounds = false
    var sample = 1
    while (maxOf(options.outWidth, options.outHeight) / sample > edge) sample *= 2
    options.inSampleSize = sample
    return requireNotNull(BitmapFactory.decodeByteArray(data, 0, data.size, options)) { Words.CouldNotOpenFile.text }
}
