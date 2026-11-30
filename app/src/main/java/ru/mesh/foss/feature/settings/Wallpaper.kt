package ru.mesh.foss.feature.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.IOException
import java.util.UUID

internal fun wallpaperSampleSize(width: Int, height: Int, limit: Int = 1920): Int {
    require(width > 0 && height > 0 && limit > 0)
    var sample = 1
    while (maxOf(width, height).toLong() > limit.toLong() * sample) sample *= 2
    return sample
}

/** Import an image chosen with SAF and keep a bounded, metadata-free copy in private storage. */
internal fun importWallpaper(context: Context, uri: Uri): File {
    require(uri.scheme == "content")
    val resolver = context.contentResolver
    val bitmap = if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize(wallpaperSampleSize(info.size.width, info.size.height))
        }
    } else {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        opts.inSampleSize = wallpaperSampleSize(opts.outWidth, opts.outHeight)
        opts.inJustDecodeBounds = false
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: throw IOException()
    }
    val file = File(context.noBackupFilesDir, "wallpaper_${UUID.randomUUID()}.jpg")
    try {
        file.outputStream().use { if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) throw IOException() }
    } catch (e: Exception) {
        file.delete()
        throw e
    } finally {
        bitmap.recycle()
    }
    return file
}

/** A downsampled separable box blur on older Android versions without RenderEffect. */
internal fun blurLegacyWallpaper(bitmap: Bitmap, blur: Float): Bitmap {
    if (blur < 1f) return bitmap
    val scale = (480f / maxOf(bitmap.width, bitmap.height)).coerceAtMost(1f)
    val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
    val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
    val small = Bitmap.createScaledBitmap(bitmap, w, h, true)
    val rgb = IntArray(w * h)
    small.getPixels(rgb, 0, w, 0, 0, w, h)
    val temp = IntArray(w * h)
    val radius = (blur * scale).toInt().coerceIn(1, 32)
    fun pass(input: IntArray, out: IntArray, lines: Int, len: Int, step: Int, offset: Int) {
        val count = radius * 2 + 1
        repeat(lines) { line ->
            val base = line * offset
            var red = 0; var green = 0; var blue = 0
            fun add(pos: Int, sign: Int) {
                val px = input[base + pos.coerceIn(0, len - 1) * step]
                red += Color.red(px) * sign
                green += Color.green(px) * sign
                blue += Color.blue(px) * sign
            }
            for (pos in -radius..radius) add(pos, 1)
            for (pos in 0 until len) {
                out[base + pos * step] = Color.rgb(red / count, green / count, blue / count)
                add(pos - radius, -1)
                add(pos + radius + 1, 1)
            }
        }
    }
    pass(rgb, temp, h, w, 1, w)
    pass(temp, rgb, w, h, w, 1)
    val result = Bitmap.createBitmap(rgb, w, h, Bitmap.Config.ARGB_8888)
    if (small !== bitmap) small.recycle()
    return result
}
