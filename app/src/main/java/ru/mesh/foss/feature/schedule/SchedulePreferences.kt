package ru.mesh.foss.feature.schedule

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.mesh.foss.core.Words
import ru.mesh.foss.ui.GlassSwitch

internal enum class ScheduleOption(val key: String, val label: Words) {
    COMPACT("schedule_compact", Words.ScheduleCompact),
    HIDE_EMPTY("schedule_hide_empty", Words.ScheduleHideEmpty),
    HIDE_EXTRA("schedule_hide_extra", Words.ScheduleHideExtra)
}

@Composable
internal fun SchedulePreferences(prefs: SharedPreferences) {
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
}
