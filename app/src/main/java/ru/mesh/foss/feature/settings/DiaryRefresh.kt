package ru.mesh.foss.feature.settings

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

internal const val DIARY_REFRESH_KEY = "diary_refresh_minutes"
internal val diaryRefreshMinutes = listOf(0, 5, 15, 30, 60)
internal val LocalDiaryRefresh = compositionLocalOf { 0 }

@Composable
internal fun DiaryRefresh(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("mesh_settings", Context.MODE_PRIVATE) }
    val owner = LocalLifecycleOwner.current
    var minutes by remember { mutableIntStateOf(prefs.getInt(DIARY_REFRESH_KEY, 15)) }
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == DIARY_REFRESH_KEY) minutes = prefs.getInt(key, 15)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    LaunchedEffect(owner, minutes) {
        if (minutes <= 0 || minutes !in diaryRefreshMinutes) return@LaunchedEffect
        val period = minutes * 60000L
        var due = SystemClock.elapsedRealtime() + period
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay((due - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
                tick++
                due = SystemClock.elapsedRealtime() + period
            }
        }
    }
    CompositionLocalProvider(LocalDiaryRefresh provides tick, content = content)
}
