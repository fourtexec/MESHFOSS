package ru.mesh.foss.feature.services

import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.ui.readPhotoBytes
import java.nio.ByteBuffer

/** Decode by the file header. The reward service provides animated WebP and a separate PNG. */
@RequiresApi(Build.VERSION_CODES.P)
internal fun decodeGiftAnimation(bytes: ByteArray): Drawable =
    ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
        val width = info.size.width
        val height = info.size.height
        require(width in 1..2048 && height in 1..2048)
        val edge = maxOf(width, height)
        if (edge > 512) decoder.setTargetSize((width * 512 / edge).coerceAtLeast(1), (height * 512 / edge).coerceAtLeast(1))
    }

@Composable
@RequiresApi(Build.VERSION_CODES.P)
internal fun GiftAnimation(client: MeshClient, url: String, fallback: @Composable () -> Unit) {
    val drawable by produceState<Drawable?>(null, client, url) {
        value = try {
            withContext(Dispatchers.IO) {
                client.getSchoolImage(url).use { decodeGiftAnimation(readPhotoBytes(it.byteStream())) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
    val image = drawable
    if (image == null) {
        fallback()
        return
    }
    AndroidView(factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
        update = { it.setImageDrawable(image) }, modifier = Modifier.fillMaxSize().testTag(if (image is Animatable) "gift-art-animation" else "gift-art-detail"))
    val playback = image as? Animatable ?: return
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(playback, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> playback.start()
                Lifecycle.Event.ON_STOP -> playback.stop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            playback.stop()
        }
    }
}
