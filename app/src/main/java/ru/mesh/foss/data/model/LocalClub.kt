package ru.mesh.foss.data.model

import com.google.gson.annotations.SerializedName
import ru.mesh.foss.core.MeshCore
import java.util.Calendar

internal data class LocalClub(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String = "",
    @SerializedName("days") val days: Set<Int> = emptySet(),
    @SerializedName("start") val start: String = "16:50",
    @SerializedName("end") val end: String = "18:20",
    @SerializedName("room") val room: String = "",
    @SerializedName("teacher") val teacher: String = "",
    @SerializedName("enabled") val enabled: Boolean = true,
) {
    val valid: Boolean get() = id.isNotBlank() && title.isNotBlank() && days.isNotEmpty() &&
        days.all { it in 1..7 } && validTimes
    val validTimes: Boolean get() = time.matches(start) && time.matches(end) && start < end

    fun occursOn(date: String): Boolean {
        val weekday = MeshCore.parseIso(date).get(Calendar.DAY_OF_WEEK)
        return enabled && (weekday + 5) % 7 + 1 in days
    }

    private companion object {
        val time = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]")
    }
}
