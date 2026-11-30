package ru.mesh.foss.data.model

import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

/** The existing result renderer understands each task's server-defined question format. */
internal data class CdzStoredResult(
    @SerializedName("attempt_info") val attempt: JsonObject?,
    @SerializedName("results") val groups: List<JsonObject>?,
)

internal data class CdzMediaMetadata(
    @SerializedName("custom_meta") val custom: JsonObject?,
    @SerializedName("file_url") val file: String?,
    @SerializedName("content_type") val type: String?,
    @SerializedName("subtitles_file_url") val subtitles: String?,
    @SerializedName("title") val title: String?,
    @SerializedName("full_cover_url") val fullCover: String?,
    @SerializedName("cover_url") val cover: String?,
)
