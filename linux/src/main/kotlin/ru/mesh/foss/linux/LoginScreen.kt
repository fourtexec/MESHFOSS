package ru.mesh.foss.linux

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.mesh.foss.data.CookieJson
import ru.mesh.foss.data.CookieRefresh
import ru.mesh.foss.data.auth.QrLoginClient

@Composable
fun LoginScreen(
    onLogin: (token: String, cookies: Map<String, String>) -> Unit,
    onPreview: () -> Unit,
) {
    var tokenText by remember { mutableStateOf("") }
    var cookieText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf<String?>(null) }
    var emailPrompt by remember { mutableStateOf<CompletableDeferred<String?>?>(null) }
    var emailValue by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun startBrowserLogin() {
        if (busy) return
        busy = true
        error = null
        status = "Готовлю сессию входа…"
        link = null
        scope.launch {
            try {
                val client = QrLoginClient()
                client.run(
                    timeoutMs = 300_000,
                    onLink = { value ->
                        link = value
                        status = "Открываю браузер. Подтвердите вход на mos.ru."
                        openBrowser(value)
                    },
                    onStatus = { status = it },
                    onEmailCodeRequired = {
                        val deferred = CompletableDeferred<String?>()
                        emailPrompt = deferred
                        val code = deferred.await()
                        emailPrompt = null
                        code
                    },
                    onToken = { token ->
                        onLogin(token, client.snapshotCookies())
                    },
                )
            } catch (e: Exception) {
                error = e.message ?: "Не удалось войти через браузер"
            } finally {
                busy = false
            }
        }
    }

    fun importCookies() {
        if (busy || cookieText.isBlank()) return
        busy = true
        error = null
        status = "Читаю cookie…"
        scope.launch {
            try {
                val jar = withContext(Dispatchers.IO) {
                    CookieJson.parse(cookieText).toMutableMap()
                }
                var token = jar["aupd_token"]?.takeIf { it.isNotBlank() }
                if (token == null) {
                    status = "Обновляю сессию по cookie…"
                    val refreshed = withContext(Dispatchers.IO) { CookieRefresh.refresh(jar) }
                    if (refreshed != null) {
                        jar.putAll(refreshed.jar)
                        token = refreshed.token
                    }
                }
                if (token.isNullOrBlank()) {
                    throw IllegalStateException("В cookie нет aupd_token и сессию не удалось обновить")
                }
                onLogin(token, jar)
            } catch (e: Exception) {
                error = e.message ?: "Не удалось импортировать cookie"
            } finally {
                busy = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(40.dp))
        Text("MESHFOSS", style = MaterialTheme.typography.displaySmall)
        Text(
            "Свободный клиент МЭШ для Linux",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(32.dp))

        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Panel("Вход через браузер") {
                Text(
                    "Откроется страница mos.ru. Подтвердите вход — приложение само дождётся токена.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = ::startBrowserLogin, enabled = !busy) {
                        Text(if (busy) "Ожидание…" else "Войти через браузер")
                    }
                    if (busy) CircularProgressIndicator(Modifier.height(20.dp))
                }
                if (link != null) {
                    // QR для входа с телефона + кликабельная ссылка для браузера.
                    QrImage(link!!)
                    Text(
                        "Ссылка: $link",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { openExternal(link!!) },
                    )
                    TextButton(onClick = { link?.let(::openBrowser) }) { Text("Открыть ещё раз") }
                }
                if (status.isNotBlank()) {
                    Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Panel("Вход по токену") {
                OutlinedTextField(
                    value = tokenText,
                    onValueChange = { tokenText = it },
                    label = { Text("Bearer-токен МЭШ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        val token = tokenText.trim()
                        if (token.isNotBlank()) onLogin(token, emptyMap())
                    },
                    enabled = !busy && tokenText.isNotBlank(),
                ) { Text("Войти по токену") }
            }

            Panel("Импорт cookie") {
                Text(
                    "Вставьте содержимое mos_cookies.json (массив name/value или плоский объект).",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = cookieText,
                    onValueChange = { cookieText = it },
                    label = { Text("cookie JSON") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = ::importCookies, enabled = !busy && cookieText.isNotBlank()) {
                    Text("Импортировать")
                }
            }

            HorizontalDivider()
            TextButton(onClick = onPreview, enabled = !busy) {
                Text("Предпросмотр без входа")
            }

            if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    val prompt = emailPrompt
    if (prompt != null) {
        AlertDialog(
            onDismissRequest = { prompt.complete(null) },
            title = { Text("Код из письма") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("МЭШ отправил код на почту. Введите его, чтобы завершить вход.")
                    OutlinedTextField(
                        value = emailValue,
                        onValueChange = { emailValue = it },
                        label = { Text("Код") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { prompt.complete(emailValue.trim()) }) { Text("Подтвердить") }
            },
            dismissButton = {
                TextButton(onClick = { prompt.complete(null) }) { Text("Отмена") }
            },
        )
    }
}

private fun openBrowser(url: String): Boolean {
    val viaDesktop = runCatching {
        java.awt.Desktop.getDesktop().browse(java.net.URI(url))
        true
    }.getOrDefault(false)
    if (viaDesktop) return true
    return runCatching {
        ProcessBuilder("xdg-open", url).start()
        true
    }.getOrDefault(false)
}
