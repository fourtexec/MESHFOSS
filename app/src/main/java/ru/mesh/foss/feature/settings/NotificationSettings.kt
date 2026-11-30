package ru.mesh.foss.feature.settings

import android.content.SharedPreferences
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ru.mesh.foss.app.MarkAlertsWorker
import ru.mesh.foss.core.*
import ru.mesh.foss.data.SessionStore
import ru.mesh.foss.ui.GlassFilterChip
import ru.mesh.foss.ui.GlassSwitch

@Composable
internal fun NotificationSettings(store: SessionStore) {
    val context = LocalContext.current
    var options by remember(store) { mutableStateOf(store.alertOptions) }
    fun set(value: MarkAlertOptions) {
        val previous = options
        options = value
        store.alertOptions = value
        if (value.minutes != previous.minutes) MarkAlertsWorker.schedule(context, store)
    }
    PreferenceToggle(Words.NotifyNew, options.newGrade) { set(options.copy(newGrade = it)) }
    PreferenceToggle(Words.NotifyChanged, options.changed) { set(options.copy(changed = it)) }
    PreferenceToggle(Words.NotifyPoints, options.points) { set(options.copy(points = it)) }
    PreferenceToggle(Words.NotifyExpiry, options.deadlines) { set(options.copy(deadlines = it)) }
    PreferenceToggle(Words.NotifyFinal, options.finals) { set(options.copy(finals = it)) }
    PreferenceToggle(Words.NotifyBirthday, options.birthdays) { set(options.copy(birthdays = it)) }
    PreferenceToggle(Words.NotifyQuiet, options.quiet) { set(options.copy(quiet = it)) }
    Text(Words.GradesTab.text)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..5).forEach { grade ->
            val selected = grade in options.values
            GlassFilterChip(selected, { set(options.copy(values = if (selected) options.values - grade else options.values + grade)) },
                { Text(grade.toString()) })
        }
    }
    MinuteChoices(Words.NotifyInterval, listOf(15, 30, 60, 120), options.minutes) { set(options.copy(minutes = it)) }
    TextButton({ MarkAlertsWorker.notify(context, Words.NotifyTest.text) }) { Text(Words.NotifyTest.text) }
}

@Composable
internal fun SyncSettings(prefs: SharedPreferences) {
    var interval by remember { mutableIntStateOf(prefs.getInt(DIARY_REFRESH_KEY, 15)) }
    var releaseChecks by remember { mutableStateOf(prefs.getBoolean("auto_check_releases", true)) }
    MinuteChoices(Words.SyncInterval, diaryRefreshMinutes, interval) {
        interval = it
        prefs.edit().putInt(DIARY_REFRESH_KEY, it).apply()
    }
    PreferenceToggle(Words.ReleaseAutoCheck, releaseChecks) {
        releaseChecks = it
        prefs.edit().putBoolean("auto_check_releases", it).apply()
    }
}

@Composable
private fun PreferenceToggle(word: Words, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(word.text, Modifier.weight(1f))
        GlassSwitch(checked, change)
    }
}

@Composable
private fun MinuteChoices(title: Words, options: List<Int>, selected: Int, choose: (Int) -> Unit) {
    Text(title.text)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (n in options) GlassFilterChip(selected == n, { choose(n) }, { Text(if (n == 0) Words.WeatherNone.text else Words.MinuteInterval(n)) })
    }
}
