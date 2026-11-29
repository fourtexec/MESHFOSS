@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package ru.mesh.foss.linux

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.mesh.foss.data.update.GitHubRelease
import ru.mesh.foss.data.update.ReleaseFeed

/**
 * Проверка обновлений Linux-клиента.
 *
 * Пакеты ставятся из deb/rpm, поэтому авто-установки нет: показываем
 * найденный релиз и открываем страницу загрузки в браузере.
 */
@Composable
fun UpdatePanel() {
    var channel by remember { mutableStateOf(LinuxSettings.updateChannel()) }
    var checking by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    var release by remember { mutableStateOf<GitHubRelease?>(null) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun check() {
        checking = true
        failure = null
        scope.launch {
            try {
                release = withContext(Dispatchers.IO) {
                    ReleaseFeed.latest(MESHFOSS_VERSION, channel)
                }
                checked = true
            } catch (e: Exception) {
                failure = e.message ?: "Не удалось проверить обновления"
            } finally {
                checking = false
            }
        }
    }

    Panel("Обновления") {
        LabeledValue("Версия", MESHFOSS_VERSION)
        Text("Канал", color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Стабильные", selected = channel == ReleaseFeed.CHANNEL_RELEASES) {
                channel = ReleaseFeed.CHANNEL_RELEASES
                LinuxSettings.setUpdateChannel(channel)
                checked = false
                release = null
            }
            Chip("Пререлизы", selected = channel == ReleaseFeed.CHANNEL_PRERELEASES) {
                channel = ReleaseFeed.CHANNEL_PRERELEASES
                LinuxSettings.setUpdateChannel(channel)
                checked = false
                release = null
            }
            Chip("Ветка linux", selected = channel == ReleaseFeed.CHANNEL_BRANCH) {
                channel = ReleaseFeed.CHANNEL_BRANCH
                LinuxSettings.setUpdateChannel(channel)
                checked = false
                release = null
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = ::check, enabled = !checking) {
                Text(if (checking) "Проверяю…" else "Проверить обновления")
            }
        }
        failure?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        val found = release
        when {
            found != null -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (channel == ReleaseFeed.CHANNEL_BRANCH) {
                        "Сборка ветки linux: ${found.tagName}"
                    } else {
                        "Доступна версия ${found.tagName}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
                found.name?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (channel == ReleaseFeed.CHANNEL_BRANCH) {
                    found.publishedAt?.takeIf { it.isNotBlank() }?.let {
                        Text("Опубликовано: ${it.take(10)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(onClick = { found.htmlUrl?.let(::openExternal) }) {
                    Text("Открыть страницу релиза")
                }
            }

            checked && failure == null -> Text(
                if (channel == ReleaseFeed.CHANNEL_BRANCH) {
                    "Сборок ветки linux в релизах пока нет."
                } else {
                    "Обновлений нет — установлена последняя версия канала."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            "AppImage/deb скачиваются со страницы релиза; клиент только сообщает о новой сборке.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
