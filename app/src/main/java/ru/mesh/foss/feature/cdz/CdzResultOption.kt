package ru.mesh.foss.feature.cdz

import androidx.compose.runtime.Composable
import ru.mesh.foss.core.Words

@Composable
internal fun CdzOptionMedia(option: CdzOption) {
    CdzRemoteImage(option.imageUrl, option.description)
    val video = option.video
    if (video != null) CdzRemoteVideo(video)
}

internal fun CdzOption.label(): String =
    text.ifBlank {
        description.ifBlank {
            if (imageUrl.isNotBlank() || video != null) "" else Words.Option.text
        }
    }
