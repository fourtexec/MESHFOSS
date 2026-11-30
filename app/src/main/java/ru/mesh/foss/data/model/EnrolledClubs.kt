package ru.mesh.foss.data.model

import com.google.gson.*
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import java.lang.reflect.Type

@JsonAdapter(EnrolledClubsAdapter::class)
data class EnrolledClubs(@SerializedName("items") val groups: List<EnrolledClub>)

class EnrolledClubsAdapter : JsonDeserializer<EnrolledClubs> {
    override fun deserialize(json: JsonElement, type: Type, context: JsonDeserializationContext): EnrolledClubs {
        val rows = if (json.isJsonObject) listOf("items", "groups", "payload")
            .mapNotNull { json.asJsonObject.get(it) }.firstOrNull { it.isJsonArray } else json
        if (rows?.isJsonArray != true) throw JsonParseException("Invalid club list")
        return EnrolledClubs(rows.asJsonArray.filter { it.isJsonObject }.map { context.deserialize(it, EnrolledClub::class.java) })
    }
}
data class EnrolledClub(
    @SerializedName(value = "id", alternate = ["group_id"]) val id: Long?,
    @SerializedName(value = "name", alternate = ["title", "group_name", "association_name"]) val name: String?,
    @SerializedName(value = "organization_name", alternate = ["school_name"]) val school: String?,
    @SerializedName("address") val address: String?,
    @SerializedName(value = "teacher_name", alternate = ["teacher"]) val teacher: String?,
    @SerializedName(value = "schedule", alternate = ["schedule_string"]) val schedule: String?,
)

val SchoolClub.isFreeClub get() = financingType != 2 &&
    (payment?.sumPerLesson ?: 0.0) <= 0 && (payment?.sumPerPeriod ?: 0.0) <= 0 &&
    (financingType != null || payment?.sumPerLesson != null || payment?.sumPerPeriod != null)
