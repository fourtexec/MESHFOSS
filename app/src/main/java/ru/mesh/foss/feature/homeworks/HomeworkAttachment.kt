package ru.mesh.foss.feature.homeworks

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.io.IOException
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source

/** Opens a fresh stream for each authorized attempt, including a 401 retry. */
internal fun homeworkAttachment(resolver: ContentResolver, uri: Uri): MultipartBody.Part {
    require(uri.scheme == ContentResolver.SCHEME_CONTENT)
    val filename = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }?.substringAfterLast('/')?.substringAfterLast('\\')?.takeIf { it.isNotBlank() } ?: "attachment"
    val type = (resolver.getType(uri) ?: "application/octet-stream").toMediaTypeOrNull()
    val body = object : RequestBody() {
        override fun contentType() = type
        override fun writeTo(sink: BufferedSink) {
            val stream = resolver.openInputStream(uri) ?: throw IOException()
            stream.source().use { sink.writeAll(it) }
        }
    }
    return MultipartBody.Part.createFormData("multipartFile", filename, body)
}
