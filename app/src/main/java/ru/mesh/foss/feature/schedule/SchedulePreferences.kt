package ru.mesh.foss.feature.schedule

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.mesh.foss.R
import ru.mesh.foss.data.DiaryPreferences
import ru.mesh.foss.core.Words
import ru.mesh.foss.ui.GlassSwitch

internal enum class ScheduleOption(val key: String, val label: Words) {
    COMPACT("schedule_compact", Words.ScheduleCompact),
    HIDE_EMPTY("schedule_hide_empty", Words.ScheduleHideEmpty),
    HIDE_EXTRA("schedule_hide_extra", Words.ScheduleHideExtra)
}

@Composable
internal fun SchedulePreferences(prefs: SharedPreferences, diary: DiaryPreferences, studentId: String?) {
    ScheduleOption.entries.forEach { option ->
        var enabled by remember(prefs, option) { mutableStateOf(prefs.getBoolean(option.key, false)) }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(option.label.text, modifier = Modifier.weight(1f))
            GlassSwitch(checked = enabled, onCheckedChange = {
                prefs.edit().putBoolean(option.key, it).apply()
                enabled = it
            })
        }
    }
    if (!studentId.isNullOrBlank()) {
        var college by remember(diary, studentId) { mutableStateOf(diary.collegeSchedule(studentId)) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.schedule_college_mode), Modifier.weight(1f))
            GlassSwitch(checked = college, onCheckedChange = { diary.setCollegeSchedule(studentId, it); college = it })
        }
    }
}
