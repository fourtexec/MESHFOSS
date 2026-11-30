package ru.mesh.foss.feature.services

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.core.Words
import ru.mesh.foss.ui.ExpressiveLoading
import ru.mesh.foss.ui.GlassButton
import ru.mesh.foss.ui.GlassCard

@Composable
internal fun <T : Any> StudyContent(load: () -> T, content: @Composable (T) -> Unit) {
    var retry by remember { mutableIntStateOf(0) }
    var value by remember { mutableStateOf<T?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(retry) {
        error = null
        try {
            value = withContext(Dispatchers.IO) { load() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = MeshCore.describeError(e)
        }
    }
    val loaded = value
    when {
        error != null -> {
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
            GlassButton(onClick = { retry++ }) { Text(Words.Retry.text) }
        }
        loaded != null -> content(loaded)
        else -> ExpressiveLoading()
    }
}

@Composable
internal fun StudyRow(title: String?, details: List<String?> = emptyList(), action: (@Composable () -> Unit)? = null) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            title?.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            details.filterNotNull().filter(String::isNotBlank).forEach { Text(it) }
            action?.invoke()
        }
    }
}
