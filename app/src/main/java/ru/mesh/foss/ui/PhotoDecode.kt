package ru.mesh.foss.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import ru.mesh.foss.core.Words
import java.io.ByteArrayOutputStream
import java.io.InputStream

internal fun readPhotoBytes(source: InputStream): ByteArray = ByteArrayOutputStream().use { output ->
    val buffer = ByteArray(8192)
    while (true) {
        val count = source.read(buffer)
        if (count < 0) break
        require(output.size() + count <= 10 * 1024 * 1024) { Words.PhotoTooLarge.text }
        output.write(buffer, 0, count)
    }
    output.toByteArray()
}

internal fun decodePhoto(source: InputStream, edge: Int): Bitmap {
    val data = readPhotoBytes(source)
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(data, 0, data.size, options)
    require(options.outWidth in 1..32768 && options.outHeight in 1..32768) { Words.CouldNotOpenFile.text }
    options.inJustDecodeBounds = false
    var sample = 1
    while (maxOf(options.outWidth, options.outHeight) / sample > edge) sample *= 2
    options.inSampleSize = sample
    return requireNotNull(BitmapFactory.decodeByteArray(data, 0, data.size, options)) { Words.CouldNotOpenFile.text }
}
