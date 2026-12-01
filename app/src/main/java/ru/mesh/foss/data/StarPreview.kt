package ru.mesh.foss.data

import com.google.gson.Gson
import okhttp3.Request
import okio.Buffer
import ru.mesh.foss.data.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** One wallet per preview client. No transaction or fixture data leaves the interceptor. */
internal class StarPreview {
    @Volatile var balance = 90
        private set
    @Volatile var dailyAvailable = true
        private set
    private var workClaimed = false
    private val friend = StarPerson(2, "Демо-участник", null, true, true, false)
    private val self = StarPerson(1, "Демо", "Ученик", true, true, false)
    private val gifts = mutableListOf(
        SchoolGift("Звезда", "За помощь однокласснику", 10, "demo-star", 100,
            "https://school.mos.ru/preview/gifts/star.png", "https://school.mos.ru/preview/gifts/star.webp"),
        SchoolGift("Бумажный кораблик", "Попутного ветра!", 65, "demo-boat", 1),
        SchoolGift("Созвездие", "Целая россыпь звёзд", 250, "demo-sky", 1),
    )
    private val history = mutableListOf(StarReceipt("Комета", null, "PUBLIC", friend, self, "2026-11-01"))

    @Synchronized
    fun route(request: Request, params: Map<String, String>, gson: Gson): Pair<Int, Any>? {
        val path = request.url.encodedPath
        if (path == "/api/additional_education/v1/ae_groups") {
            return 200 to mapOf("groups" to listOf(mapOf("group_id" to 421, "group_name" to "Робототехника", "schedule_string" to "Ср 16:00")))
        }
        if (path == "/preview/gifts/star.png" || path == "/preview/gifts/star.webp") {
            val stream = javaClass.getResourceAsStream("/preview-gifts/" + path.substringAfterLast('/'))
                ?: return 404 to emptyMap<String, String>()
            return 200 to stream.use { it.readBytes() }
        }
        val prefix = "/api/gamification/v1/"
        if (!path.startsWith(prefix)) return null
        val route = path.removePrefix(prefix)
        fun <T> body(type: Class<T>): T {
            val buffer = Buffer()
            requireNotNull(request.body).writeTo(buffer)
            return gson.fromJson(buffer.readUtf8(), type)
        }
        val work = StarWork("demo-work", "Знакомство с библиотекой", "Прочитать рассказ", 20,
            if (workClaimed) "WON" else "ACCESSIBLE", !workClaimed, listOf(StarMaterial("Рассказ")))
        val previous = work.copy(id = "demo-won", state = "WON", available = false)
        val conflict = 409 to emptyMap<String, String>()
        return when {
            route == "classes/search" -> 200 to listOf(StarClass("demo-class", null, 7, "Б"))
            route == "persons/search" -> 200 to listOf(friend)
            route == "persons" && params["gamificationId"] == "DEMO-FRIEND" -> 200 to friend
            route == "persons" && params["gamificationId"] == "DEMO-SELF" -> 200 to self
            route == "persons" -> 404 to emptyMap<String, String>()
            route == "persons/rating" -> 200 to mapOf("content" to listOf(mapOf("firstName" to friend.first, "rating" to 1, "spentPoints" to 20)))
            route == "rewards/search" -> {
                val query = body(GiftQuery::class.java)
                200 to GiftResults(gifts.filter { (it.stock ?: 1) > 0 }.page(query.pagination))
            }
            route == "profiles/1/works/search" -> {
                val query = body(StarWorkQuery::class.java)
                200 to StarRows(listOf(work, previous).filter { it.state in query.filters.states }.page(query.page))
            }
            route == "profiles/1/works/demo-work" -> 200 to work
            route == "profiles/1/works/demo-won" -> 200 to previous
            route == "profiles/1/works/demo-work/points" && !workClaimed -> {
                workClaimed = true
                balance += requireNotNull(work.points)
                200 to Unit
            }
            route == "rewards/system_gift" && dailyAvailable -> {
                dailyAvailable = false
                balance += 150
                200 to Unit
            }
            route == "rewards/system_gift" || route.endsWith("/points") -> conflict
            route == "profiles/1/rewards" || route == "profiles/2/rewards" -> {
                val id = route.split('/')[1].toLong()
                val sent = params["from"] == "ME"
                val rows = history.filter {
                    if (sent) it.sender?.id == id && it.recipient?.id != id else it.recipient?.id == id
                }
                200 to StarHistory(rows.page(body(StarHistoryQuery::class.java).page))
            }
            route.startsWith("profiles/1/rewards/") && request.method == "POST" -> {
                val gift = gifts.firstOrNull { it.id == route.substringAfterLast('/') } ?: return conflict
                val input = body(StarGiftSend::class.java)
                val target = listOf(self, friend).firstOrNull { it.id == input.recipients.singleOrNull() } ?: return conflict
                val cost = requireNotNull(gift.cost)
                val stock = requireNotNull(gift.stock)
                if (balance < cost || stock <= 0 || input.mode !in listOf("PUBLIC", "PRIVATE")) return conflict
                gifts[gifts.indexOf(gift)] = gift.copy(stock = stock - 1)
                balance -= cost
                history.add(0, StarReceipt(gift.title, input.comment, input.mode, self, target, timestamp(), gift.image, gift.animation))
                200 to Unit
            }
            else -> null
        }
    }

    private fun <T> List<T>.page(page: GiftPage) = drop((page.page - 1) * page.size).take(page.size)

    private fun timestamp() = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date())
}
