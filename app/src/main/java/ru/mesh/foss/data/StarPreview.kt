package ru.mesh.foss.data

import com.google.gson.Gson
import okhttp3.Request
import okio.Buffer
import ru.mesh.foss.data.model.StarWorkQuery

internal fun starPreview(request: Request, params: Map<String, String>, gson: Gson): Pair<Int, Any>? {
    val path = request.url.encodedPath
    if (path == "/api/additional_education/v1/ae_groups") {
        return 200 to mapOf("groups" to listOf(mapOf("group_id" to 421, "group_name" to "Робототехника", "schedule_string" to "Ср 16:00")))
    }
    val prefix = "/api/gamification/v1/"
    if (!path.startsWith(prefix)) return null
    val route = path.removePrefix(prefix)
    val friend = mapOf("id" to 2, "firstName" to "Демо-участник", "gamificationId" to "DEMO-FRIEND",
        "isReceiveRewardsAllowed" to true, "isShowRewardsAllowed" to true)
    val work = mapOf("id" to "demo-work", "name" to "Знакомство с библиотекой", "description" to "Прочитать рассказ",
        "points" to 20, "state" to "ACCESSIBLE", "isPointsAvailable" to true,
        "materials" to listOf(mapOf("title" to "Рассказ")))
    return when {
        route == "classes/search" -> 200 to listOf(mapOf("uid" to "demo-class", "parallelId" to 7, "letter" to "Б"))
        route == "persons/search" -> 200 to listOf(friend)
        route == "persons" && params["gamificationId"] == "DEMO-FRIEND" -> 200 to friend
        route == "persons" -> 404 to emptyMap<String, String>()
        route == "persons/rating" -> 200 to mapOf("content" to listOf(mapOf("firstName" to "Демо-участник", "rating" to 1, "spentPoints" to 20)))
        route == "profiles/1/works/search" -> {
            val buffer = Buffer()
            request.body?.writeTo(buffer)
            val query = gson.fromJson(buffer.readUtf8(), StarWorkQuery::class.java)
            val rows = if ("WON" in query.filters.states) listOf(work + mapOf("id" to "demo-won", "state" to "WON", "isPointsAvailable" to false)) else listOf(work)
            200 to mapOf("content" to rows)
        }
        route == "profiles/1/works/demo-work" -> 200 to work
        route == "profiles/1/works/demo-won" -> 200 to (work + mapOf("id" to "demo-won", "state" to "WON", "isPointsAvailable" to false))
        route == "profiles/1/rewards" || route == "profiles/2/rewards" -> 200 to mapOf("content" to listOf(
            mapOf("name" to "Комета", "sendingMode" to "PUBLIC", "from" to friend, "to" to friend, "purchasedAt" to "2026-11-01")))
        else -> null
    }
}
