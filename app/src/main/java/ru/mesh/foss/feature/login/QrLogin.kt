@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.mesh.foss.feature.login

import ru.mesh.foss.core.*
import ru.mesh.foss.data.*
import ru.mesh.foss.data.auth.QrLoginClient
import ru.mesh.foss.ui.*
import ru.mesh.foss.R
import ru.mesh.foss.app.MainActivity

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Главный вход: восстановить сессию по кукам либо получить QR-ссылку,
 * открыть её и дождаться токена.
 */
@Composable
fun QrLoginPanel(
    onLogin: (String) -> Unit,
    loading: Boolean = false,
    onLink: (String?) -> Unit = {},
    restoreSession: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var running by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf<String?>(null) }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(link) { onLink(link) }
    var status by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var awaitingEmail by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    val emailDeferred = remember { mutableStateOf<CompletableDeferred<String?>?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var autoOpenJob by remember { mutableStateOf<Job?>(null) }
    var countdown by remember { mutableIntStateOf(0) }
    val store = remember { SessionStore(context) }
    var restoring by remember { mutableStateOf(false) }
    var restoreHint by remember { mutableStateOf<String?>(null) }

    fun launchBrowser(value: String) {
        val opened = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(value)))
        }.isSuccess
        if (!opened) error = Words.CouldNotOpenLink.text
    }

    fun openLinkNow(value: String) {
        autoOpenJob?.cancel()
        autoOpenJob = null
        countdown = 0
        launchBrowser(value)
    }

    fun cancel() {
        job?.cancel()
        job = null
        autoOpenJob?.cancel()
        autoOpenJob = null
        countdown = 0
        emailDeferred.value = null
        running = false
        awaitingEmail = false
        link = null
        status = ""
        error = null
    }

    fun start() {
        if (running) return
        running = true
        error = null
        link = null
        countdown = 0
        status = Words.PreparingQrSession.text
        awaitingEmail = false
        emailInput = ""
        val client = QrLoginClient()
        job = scope.launch {
            try {
                client.run(
                    timeoutMs = 300_000,
                    onLink = { value ->
                        link = value
                        status = Words.SignInInBrowserAndReturn.text
                        // Даём пользователю прочитать подсказку и сами открываем
                        // браузер через три секунды.
                        autoOpenJob?.cancel()
                        autoOpenJob = scope.launch {
                            for (seconds in 3 downTo 1) {
                                countdown = seconds
                                delay(1_000)
                            }
                            countdown = 0
                            autoOpenJob = null
                            if (link == value) launchBrowser(value)
                        }
                    },
                    onStatus = { status = it },
                    onEmailCodeRequired = {
                        awaitingEmail = true
                        status = Words.EnterYourEmailCode.text
                        val deferred = CompletableDeferred<String?>()
                        emailDeferred.value = deferred
                        val result = deferred.await()
                        awaitingEmail = false
                        emailDeferred.value = null
                        result
                    },
                    onToken = { token ->
                        // Куки от QR-входа — на долгую жизнь: по ним панель
                        // восстановит сессию, когда токен устареет.
                        runCatching {
                            val snapshot = client.snapshotCookies()
                            if (snapshot.isNotEmpty()) {
                                store.authCookies = JSONObject(snapshot).toString()
                            }
                        }
                        autoOpenJob?.cancel()
                        autoOpenJob = null
                        countdown = 0
                        running = false
                        link = null
                        status = ""
                        emailInput = ""
                        onLogin(token)
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: Words.QrSignInFailed.text
                autoOpenJob?.cancel()
                autoOpenJob = null
                countdown = 0
                link = null
                running = false
                awaitingEmail = false
            }
        }
    }

    // Восстановление по сохранённым кукам: токен устарел, но куки от прошлого
    // QR-входа ещё живы — новый токен получаем без повторного QR (refresh.sh).
    // QR остаётся запасным путём, когда кук нет или МЭШ их не принял.
    LaunchedEffect(restoreSession) {
        if (!restoreSession) return@LaunchedEffect
        val raw = store.authCookies
        if (raw.isNullOrBlank()) return@LaunchedEffect
        restoring = true
        restoreHint = Words.RestoringSavedSession.text
        try {
            val json = JSONObject(raw)
            val jar = mutableMapOf<String, String>()
            json.keys().forEach { key -> jar[key] = json.optString(key) }
            val result = withContext(Dispatchers.IO) { CookieRefresh.refresh(jar) }
            if (result != null) {
                // Ротация кук (Ltpatoken2/session-cookie) — сохраняем обратно.
                store.authCookies = JSONObject(result.jar).toString()
                restoreHint = null
                onLogin(result.token)
            } else {
                restoreHint = Words.SessionExpiredSignInByQr.text
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            restoreHint = Words.CouldNotRestoreSessionSignInByQr.text
        } finally {
            restoring = false
        }
    }

    Column(modifier = Modifier.fillMaxWidth().glassPane().padding(20.dp)) {
        Text(
            Words.SignInWithAQrLink.text,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            Words.QrSignInDescription.text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        restoreHint?.let { hint ->
            Spacer(Modifier.height(6.dp))
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
        GlassButton(
            onClick = {
                val value = link
                if (value != null) openLinkNow(value) else start()
            },
            enabled = !restoring && !loading && (!running || link != null),
            shape = if (LocalDesign.current == Design.LIQUID) Liquid.ButtonShape else MaterialTheme.shapes.extraLarge,
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 18.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
        ) {
            if (restoring || (running && link == null)) {
                LoadingIndicator(modifier = Modifier.size(22.dp))
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_qr_code),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                when {
                    restoring -> Words.RestoringSession.text
                    loading -> Words.SignInToMesh.text
                    running && link == null -> Words.PreparingQrSession.text
                    link != null -> Words.OpenLink.text
                    else -> Words.BigQrSignInButton.text
                },
                style = MaterialTheme.typography.titleMedium
            )
        }

        link?.let { value ->
            Spacer(Modifier.height(10.dp))
            if (landscape) {
                // На горизонтальном экране QR рядом со ссылкой, а не в инструментах.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        value,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.weight(1f).clickable { openLinkNow(value) }
                    )
                    Spacer(Modifier.width(10.dp))
                    QrCodeImage(value, size = 104.dp)
                }
            } else {
                Text(
                    value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { openLinkNow(value) }
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                Words.SignInInBrowserAndReturn.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (countdown > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    Words.QrBrowserOpensIn(countdown),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (running && link == null && status.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (running) {
            TextButton(onClick = { cancel() }) {
                Text(Words.CancelQrSignIn.text)
            }
        }

        if (awaitingEmail) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = emailInput,
                onValueChange = { emailInput = it },
                label = { Text(Words.EmailCode.text) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(
                    onClick = { emailDeferred.value?.complete(emailInput) },
                    enabled = emailInput.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(Words.Confirm.text)
                }
                GlassOutlinedButton(
                    onClick = { emailDeferred.value?.complete(null) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(Words.Cancel.text)
                }
            }
        }

        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
