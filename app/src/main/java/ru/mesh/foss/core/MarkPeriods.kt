package ru.mesh.foss.core

import org.json.JSONArray
import org.json.JSONObject

/** Reconcile the existing normalized diary records. Equal, unidentified marks may be separate assignments. */
internal fun mergeMarkSources(first: List<JSONObject>, second: List<JSONObject>): List<JSONObject> {
    fun fingerprint(mark: JSONObject) = listOf("date", "markText", "weight", "controlForm", "pointDeadline").map(mark::optString)
    val ids = mutableSetOf<String>()
    val counts = mutableMapOf<List<String>, Int>()
    return buildList {
        for (source in listOf(first, second)) {
            val seen = mutableMapOf<List<String>, Int>()
            for (mark in source) {
                val id = mark.optString("id")
                if (id.isNotBlank()) {
                    if (ids.add(id)) add(mark)
                } else {
                    val key = fingerprint(mark)
                    val occurrence = (seen[key] ?: 0) + 1
                    seen[key] = occurrence
                    if (occurrence > (counts[key] ?: 0)) add(mark)
                }
            }
            for ((key, count) in seen) counts[key] = maxOf(counts[key] ?: 0, count)
        }
    }
}

private fun JSONArray?.objects(): List<JSONObject> =
    (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it) }

internal fun JSONObject.matchingPeriod(term: DiaryPeriod?): JSONObject? {
    if (term == null) return null
    val periods = optJSONArray("periods").objects()
    fun day(period: JSONObject, field: String) = period.optString(field).takeIf { it.isNotBlank() }
    return periods.firstOrNull { day(it, "start") == term.from && day(it, "end") == term.to }
        ?: periods.firstOrNull { it.optString("title").equals(term.title, ignoreCase = true) &&
            (day(it, "start") == null || day(it, "start") == term.from) &&
            (day(it, "end") == null || day(it, "end") == term.to) }
}

internal fun JSONObject.marksFor(term: DiaryPeriod?): List<JSONObject> {
    val all = optJSONArray("marks").objects()
    if (term == null) return all
    val nested = matchingPeriod(term)?.optJSONArray("marks").objects().filter {
        it.optString("date").let { day -> day.isBlank() || term.contains(day) }
    }
    return mergeMarkSources(nested, all.filter { term.contains(it.optString("date")) })
}

internal fun List<JSONObject>.diaryAverage(weighted: Boolean): Double? {
    var total = 0.0
    var weights = 0.0
    for (mark in this) {
        val value = MeshCore.asNullableDouble(mark.opt("value"))?.takeIf { it in 1.0..5.0 } ?: continue
        val weight = if (weighted) MeshCore.asNullableDouble(mark.opt("weight"))?.takeIf { it.isFinite() && it > 0 } ?: 1.0 else 1.0
        total += value * weight
        weights += weight
    }
    return if (weights > 0) total / weights else null
}

/** Each graded subject contributes once, irrespective of how often the class meets. */
internal fun diaryGpa(marks: List<JSONObject>, weighted: Boolean): Double? = MeshCore.mean(
    marks.groupBy { it.optString("subjectId").ifBlank { it.optString("subjectName") } }
        .values.mapNotNull { it.diaryAverage(weighted) }
)

internal fun JSONObject.reportedPeriodAverage(term: DiaryPeriod?): Double? {
    val value = if (term != null) matchingPeriod(term)?.opt("reportedAverage")
        else if (optJSONArray("periods").objects().isEmpty()) opt("average") else null
    return MeshCore.asNullableDouble(value)?.takeIf { it in 1.0..5.0 }
}
