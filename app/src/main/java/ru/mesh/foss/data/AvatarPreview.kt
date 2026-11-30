package ru.mesh.foss.data

import okhttp3.Request
import ru.mesh.foss.data.model.ProfileAvatar

/** Private demo state belongs to this client's mock interceptor. */
internal class AvatarPreview {
    private val base = "/api/avatarmanagement/v1/" + PreviewMockInterceptor.PREVIEW_PERSON_ID
    private val avatars = mutableListOf<ProfileAvatar>()
    private var nextId = 1L

    @Synchronized
    fun route(request: Request): Pair<Int, Any>? {
        val path = request.url.encodedPath
        if (path != base && !path.startsWith("$base/")) return null
        val id = path.substringAfterLast('/').toLongOrNull()
        return when (request.method) {
            "GET" -> 200 to avatars.toList()
            "POST" -> {
                val avatar = ProfileAvatar(nextId++, "https://school.mos.ru/preview/avatar.png", true)
                for (i in avatars.indices) avatars[i] = avatars[i].copy(isDefault = false)
                avatars.add(avatar)
                200 to avatar
            }
            "PATCH" -> {
                for (i in avatars.indices) avatars[i] = avatars[i].copy(isDefault = avatars[i].id == id)
                200 to emptyMap<String, Any>()
            }
            "DELETE" -> {
                avatars.removeAll { it.id == id }
                if (avatars.isNotEmpty() && avatars.none { it.isDefault == true }) avatars[0] = avatars.first().copy(isDefault = true)
                200 to emptyMap<String, Any>()
            }
            else -> 405 to emptyMap<String, Any>()
        }
    }
}
