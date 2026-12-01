package ru.mesh.foss.data

import android.content.SharedPreferences
import ru.mesh.foss.core.DiaryTermMode
import ru.mesh.foss.core.GradeThresholds

internal class DiaryPreferences(private val prefs: SharedPreferences) {
    var hideDone: Boolean
        get() = prefs.getBoolean("hide_done", false)
        set(value) { prefs.edit().putBoolean("hide_done", value).apply() }
    fun collegeSchedule(studentId: String?) = !studentId.isNullOrBlank() && prefs.getBoolean("college_schedule_$studentId", false)
    fun setCollegeSchedule(studentId: String, value: Boolean) { prefs.edit().putBoolean("college_schedule_$studentId", value).apply() }
    var marksMode: String
        get() = prefs.getString("marks_mode", null)?.takeIf { it == "date" || it == "subject" } ?: "date"
        set(value) { prefs.edit().putString("marks_mode", value).apply() }
    var weighted: Boolean
        get() = prefs.getBoolean("weighted", true)
        set(value) { prefs.edit().putBoolean("weighted", value).apply() }
    var terms: DiaryTermMode
        get() = DiaryTermMode.entries.firstOrNull { it.name == prefs.getString("terms", null) } ?: DiaryTermMode.AUTO
        set(value) { prefs.edit().putString("terms", value.name).remove("selected_term").apply() }
    var selectedPeriod: String?
        get() = prefs.getString("selected_term", null)
        set(value) { prefs.edit().putString("selected_term", value).apply() }
    var thresholds: GradeThresholds?
        get() {
            val values = prefs.getString("thresholds", null)?.split('|')?.mapNotNull(String::toDoubleOrNull) ?: return null
            return if (values.size == 3) GradeThresholds(values[0], values[1], values[2]).takeIf { it.valid } else null
        }
        set(value) { prefs.edit().putString("thresholds", value?.run { "$three|$four|$five" }).apply() }
    fun clear() = prefs.edit().clear().apply()
}
