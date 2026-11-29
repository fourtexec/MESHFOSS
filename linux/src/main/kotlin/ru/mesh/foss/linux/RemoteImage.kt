package ru.mesh.foss.linux

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Загрузка картинок ЦДЗ.
 *
 * OkHttp здесь допустим по AGENTS.md: это поток байтов изображения, а не
 * JSON-API, поэтому Retrofit-конвертер не нужен.
 */
private val imageClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .followRedirects(true)
        .build()
}

private val imageCache = object : LinkedHashMap<String, ImageBitmap>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean =
        size > 32
}

private suspend fun loadImage(url: String): ImageBitmap? {
    synchronized(imageCache) { imageCache[url] }?.let { return it }
    return withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (X11; Linux x86_64) MESHFOSS")
                .build()
            imageClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val bytes = response.body?.bytes() ?: return@use null
                org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap()
            }
        }.getOrNull()?.also { bitmap ->
            synchronized(imageCache) { imageCache[url] = bitmap }
        }
    }
}

@Composable
fun RemoteImage(url: String, modifier: Modifier = Modifier) {
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(url) { mutableStateOf(false) }

    LaunchedEffect(url) {
        val loaded = loadImage(url)
        bitmap = loaded
        failed = loaded == null
    }

    val image = bitmap
    when {
        image != null -> Image(
            bitmap = image,
            contentDescription = null,
            modifier = modifier.fillMaxWidth(),
            contentScale = ContentScale.Fit,
        )

        failed -> Text(
            "Не удалось загрузить изображение",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = modifier.padding(vertical = 4.dp),
        )

        else -> Box(modifier.fillMaxWidth().height(80.dp))
    }
}

/** Открыть ссылку в системном браузере/плеере. */
fun openExternal(url: String): Boolean {
    val viaDesktop = runCatching {
        java.awt.Desktop.getDesktop().browse(java.net.URI(url))
        true
    }.getOrDefault(false)
    if (viaDesktop) return true
    return runCatching {
        ProcessBuilder("xdg-open", url).start()
        true
    }.getOrDefault(false)
}
