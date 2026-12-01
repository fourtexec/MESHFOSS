package ru.mesh.foss.data.model

import com.google.gson.annotations.SerializedName

data class StarProfile(
    @SerializedName("id") val id: Long?,
    @SerializedName("gamificationId") val code: String?,
    @SerializedName("balance") val balance: Int?,
    @SerializedName("level") val level: Int?,
    @SerializedName("points") val xp: Int?,
    @SerializedName("nextLevelXp") val nextXp: Int?,
    @SerializedName("dailyGiftAvailable") val dailyGift: Boolean?,
)
data class StarPerson(
    @SerializedName("id") val id: Long?,
    @SerializedName("firstName") val first: String?,
    @SerializedName("lastName") val last: String?,
    @SerializedName("isReceiveRewardsAllowed") val accepts: Boolean?,
    @SerializedName("isShowRewardsAllowed") val showsGifts: Boolean?,
    @SerializedName("isBirthdayToday") val birthday: Boolean?,
) {
    val name get() = listOfNotNull(first, last).filter { it.isNotBlank() }.joinToString(" ")
}
data class StarClass(
    @SerializedName("uid") val uid: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("parallelId") val grade: Int?,
    @SerializedName("letter") val letter: String?,
) {
    val label get() = name?.takeIf { it.isNotBlank() } ?: listOfNotNull(grade, letter).joinToString(" ")
}
data class StarSchoolFilter(@SerializedName("organizationId") val school: Long)
data class StarClassQuery(@SerializedName("filters") val filters: StarSchoolFilter)
data class StarClassFilter(
    @SerializedName("classUid") val uid: String,
    @SerializedName("startedAt") val start: String? = null,
    @SerializedName("endedAt") val end: String? = null,
)
data class StarSort(@SerializedName("orderBy") val field: String, @SerializedName("direction") val direction: String)
data class StarPeopleQuery(
    @SerializedName("filters") val filters: StarClassFilter,
    @SerializedName("sorting") val sort: StarSort = StarSort("firstName", "ASC"),
    @SerializedName("pagination") val page: GiftPage? = null,
)
data class StarRank(
    @SerializedName("firstName") val first: String?,
    @SerializedName("lastName") val last: String?,
    @SerializedName("rating") val rank: Int?,
    @SerializedName("spentPoints") val spent: Int?,
)
data class StarRows<T>(@SerializedName("content") val rows: List<T>?)
data class StarWorkFilter(
    @SerializedName("states") val states: List<String>,
    @SerializedName("parallelIds") val grades: List<Int>?,
    @SerializedName("workTypeIds") val types: List<Int> = listOf(0),
)
data class StarWorkQuery(@SerializedName("filters") val filters: StarWorkFilter, @SerializedName("pagination") val page: GiftPage)
data class StarWork(
    @SerializedName("id") val id: String?,
    @SerializedName(value = "name", alternate = ["title"]) val title: String?,
    @SerializedName("description") val description: String?,
    @SerializedName(value = "points", alternate = ["coinsCount"]) val points: Int?,
    @SerializedName("state") val state: String?,
    @SerializedName("isPointsAvailable") val available: Boolean?,
    @SerializedName("materials") val materials: List<StarMaterial>?,
) {
    val claimable get() = !id.isNullOrBlank() && state == "ACCESSIBLE" && available == true
}
data class StarMaterial(@SerializedName(value = "title", alternate = ["name"]) val title: String?)
data class StarGiftSend(
    @SerializedName("comment") val comment: String,
    @SerializedName("recipientProfileIds") val recipients: List<Long>,
    @SerializedName("sendingMode") val mode: String,
)
data class StarHistoryQuery(
    @SerializedName("pagination") val page: GiftPage,
    @SerializedName("sorting") val sort: StarSort = StarSort("purchasedAt", "DESC"),
)
data class StarHistory(
    @SerializedName("data") private val data: List<StarReceipt>?,
    @SerializedName("items") private val items: List<StarReceipt>? = null,
    @SerializedName("content") private val content: List<StarReceipt>? = null,
) {
    val gifts get() = data ?: content ?: items.orEmpty()
}
data class StarReceipt(
    @SerializedName("name") val name: String?,
    @SerializedName("comment") val comment: String?,
    @SerializedName("sendingMode") val mode: String?,
    @SerializedName("from") val sender: StarPerson?,
    @SerializedName("to") val recipient: StarPerson?,
    @SerializedName("purchasedAt") val date: String?,
    @SerializedName("imageUrl") val image: String? = null,
    @SerializedName("animationUrl") val animation: String? = null,
) {
    fun visiblePerson(sent: Boolean) = if (sent) recipient?.name else sender?.name?.takeIf { mode == "PUBLIC" }
}

fun SchoolGift.canSend(profile: StarProfile, person: StarPerson): Boolean =
    !id.isNullOrBlank() && cost != null && cost >= 0 && profile.balance != null && profile.balance >= cost &&
        (stock == null || stock > 0) && (profile.id ?: 0) > 0 && (person.id ?: 0) > 0 &&
        (person.id == profile.id || person.accepts == true)

fun matchesGiftTier(cost: Int?, tier: Int): Boolean = when (tier) {
    1 -> cost != null && cost in 0..50
    2 -> cost != null && cost in 51..200
    3 -> cost != null && cost > 200
    else -> true
}
