package ru.mesh.foss.feature.services

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.core.Words
import ru.mesh.foss.ui.*

@Composable
internal fun <T> SchoolChoices(options: List<T>, selected: T?, label: (T) -> String, choose: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { item -> GlassFilterChip(item == selected, { choose(item) }, { Text(label(item)) }) }
    }
}

/** Call inside key(account, pupil, query) so a switch discards the previous result immediately. */
@Composable
internal fun <T> SchoolLoad(load: () -> T, content: @Composable (T) -> Unit) {
    var data by remember { mutableStateOf<T?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        error = null
        try {
            data = withContext(Dispatchers.IO) { load() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = MeshCore.describeError(e)
        }
    }
    val current = data
    when {
        error != null -> {
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
            TextButton({ attempt++ }) { Text(Words.Retry.text) }
        }
        current != null -> content(current)
        else -> ExpressiveLoading()
    }
}

@Composable
internal fun SchoolCard(title: String?, detail: List<String?> = emptyList(), actions: @Composable ColumnScope.() -> Unit = {}) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!title.isNullOrBlank()) Text(title, style = MaterialTheme.typography.titleMedium)
            detail.filterNotNull().filter(String::isNotBlank).distinct().forEach { Text(it) }
            actions()
        }
    }
}

@Composable
internal fun <T> SchoolPage(pageSize: Int, load: (Int) -> List<T>, visible: (T) -> Boolean = { true },
                            row: @Composable (T) -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(1) }
    key(page) {
        SchoolLoad({ load(page) }) { result ->
            val filtered = result.filter(visible)
            LazyColumn(contentPadding = PaddingValues(bottom = LocalLiquidBottomPadding.current),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (filtered.isEmpty()) item { Text(Words.NoData.text) }
                items(filtered) { row(it) }
                if (page > 1 || result.size >= pageSize) item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton({ page-- }, enabled = page > 1) { Text(Words.StarPrevPage.text) }
                        TextButton({ page++ }, enabled = result.size >= pageSize) { Text(Words.StarNextPage.text) }
                    }
                }
            }
        }
    }
}
