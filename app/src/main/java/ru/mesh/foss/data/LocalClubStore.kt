package ru.mesh.foss.data

import android.content.SharedPreferences
import com.google.gson.Gson
import org.json.JSONObject
import ru.mesh.foss.data.model.LocalClub

internal class LocalClubStore(private val prefs: SharedPreferences) {
    private val gson = Gson()

    private fun key(student: String, preview: Boolean) =
        if (preview) "demo_clubs_$student" else "local_clubs_$student"

    fun read(student: String, preview: Boolean): List<LocalClub> {
        val json = prefs.getString(key(student, preview), null) ?: return emptyList()
        return runCatching { gson.fromJson(json, Array<LocalClub>::class.java).filter { it.valid } }
            .getOrDefault(emptyList())
    }

    fun save(student: String, preview: Boolean, club: LocalClub): List<LocalClub> {
        require(club.valid)
        return update(student, preview) { clubs ->
            if (clubs.any { it.id == club.id }) clubs.map { if (it.id == club.id) club else it } else clubs + club
        }
    }

    fun delete(student: String, preview: Boolean, id: String) =
        update(student, preview) { clubs -> clubs.filterNot { it.id == id } }

    private fun update(student: String, preview: Boolean, change: (List<LocalClub>) -> List<LocalClub>): List<LocalClub> =
        synchronized(prefs) {
            val next = change(read(student, preview))
            prefs.edit().putString(key(student, preview), gson.toJson(next)).apply()
            next
        }
}

/** Match the existing diary UI representation. Local entries have no remote lesson ID. */
internal fun localClubLessons(clubs: List<LocalClub>, date: String): List<JSONObject> =
    clubs.filter { it.occursOn(date) }.map { club ->
        JSONObject().put("source", "LOCAL_CLUB").put("date", date).put("subject", club.title)
            .put("begin", club.start).put("end", club.end).put("room", club.room).put("teacher", club.teacher)
    }
