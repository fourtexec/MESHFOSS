package ru.mesh.foss.linux

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.core.Words
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.PreviewMockInterceptor

@Composable
fun LinuxApp(
    design: String,
    accent: String,
    onDesignChange: (String) -> Unit,
    onAccentChange: (String) -> Unit,
) {
    val registry = remember { LinuxAccountRegistry() }
    var scope by remember { mutableStateOf(registry.activeScope) }

    key(scope) {
        AccountSession(
            registry = registry,
            scope = scope,
            design = design,
            accent = accent,
            onDesignChange = onDesignChange,
            onAccentChange = onAccentChange,
            onSwitchAccount = { next ->
                registry.setActive(next)
                scope = next
            },
            onAddAccount = {
                val account = registry.add("Аккаунт ${registry.accounts().size}")
                scope = account.scope
            },
            onRemoveAccount = { target ->
                if (registry.remove(target)) {
                    scope = registry.activeScope
                }
            },
        )
    }
}

@Composable
private fun AccountSession(
    registry: LinuxAccountRegistry,
    scope: String,
    design: String,
    accent: String,
    onDesignChange: (String) -> Unit,
    onAccentChange: (String) -> Unit,
    onSwitchAccount: (String) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (String) -> Unit,
) {
    val store = remember(scope) { LinuxSessionStore(scope) }
    val client = remember(scope) { buildMeshClient(store) }
    val previewClient = remember {
        MeshClient(
            token = PreviewMockInterceptor.PREVIEW_TOKEN,
            profileId = PreviewMockInterceptor.PREVIEW_STUDENT_ID,
            previewMode = true,
        )
    }

    var profile by remember(scope) { mutableStateOf<JSONObject?>(null) }
    var mode by remember(scope) {
        mutableStateOf(if (store.token.isNullOrBlank()) "login" else "boot")
    }
    var preview by remember(scope) { mutableStateOf(false) }
    var error by remember(scope) { mutableStateOf<String?>(null) }
    var bootKey by remember(scope) { mutableIntStateOf(0) }

    val activeClient = if (preview) previewClient else client

    fun applyProfile(prof: JSONObject, target: MeshClient): Boolean {
        profile = prof
        val child = prof.optJSONArray("children")?.objects()?.firstOrNull()
        val studentId = child?.str("id")?.takeIf { it.isNotBlank() }
        val personId = child?.str("personId")?.takeIf { it.isNotBlank() }
        store.studentId = studentId
        store.personId = personId
        store.studentName = child?.str("name")?.takeIf { it.isNotBlank() }
        store.parentName = prof.optJSONObject("parent")?.str("name")?.takeIf { it.isNotBlank() }
        store.save()
        target.profileId = studentId
        return studentId != null && personId != null
    }

    fun acceptLogin(token: String, cookies: Map<String, String>) {
        store.token = token
        if (cookies.isNotEmpty()) {
            store.authCookies = JSONObject(cookies as Map<*, *>).toString()
        }
        store.save()
        client.token = token
        client.profileId = null
        preview = false
        error = null
        mode = "boot"
        bootKey++
    }

    LaunchedEffect(mode, preview, bootKey) {
        if (mode != "boot") return@LaunchedEffect
        error = null
        try {
            val prof = withContext(Dispatchers.IO) { activeClient.fetchProfile() }
            if (applyProfile(prof, activeClient)) {
                mode = "main"
            } else {
                error = "В профиле не найден ученик"
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить профиль"
            val unauthorized = (e as? MeshCore.MeshError)?.code == "unauthorized" ||
                e.message?.contains("unauthorized", ignoreCase = true) == true
            if (!preview && unauthorized) {
                store.token = null
                store.save()
                mode = "login"
            }
        }
    }

    when (mode) {
        "login" -> LoginScreen(
            onLogin = ::acceptLogin,
            onPreview = {
                preview = true
                error = null
                mode = "boot"
                bootKey++
            },
        )

        "boot" -> {
            val message = error
            if (message != null) {
                ErrorBox(message) {
                    error = null
                    bootKey++
                }
            } else {
                LoadingBox(if (preview) "Готовлю предпросмотр…" else "Загружаю профиль…")
            }
        }

        else -> MainShell(
            client = activeClient,
            store = store,
            profile = profile ?: JSONObject(),
            preview = preview,
            registry = registry,
            design = design,
            accent = accent,
            onDesignChange = onDesignChange,
            onAccentChange = onAccentChange,
            onSwitchAccount = onSwitchAccount,
            onAddAccount = onAddAccount,
            onRemoveAccount = onRemoveAccount,
            onLogout = {
                store.token = null
                store.save()
                client.token = null
                client.profileId = null
                profile = null
                preview = false
                mode = "login"
            },
        )
    }
}

private fun buildMeshClient(store: LinuxSessionStore): MeshClient = MeshClient(
    baseUrl = MeshCore.HOST,
    token = store.token,
    profileId = store.studentId,
    onToken = { fresh ->
        store.token = fresh
        store.save()
    },
    cookieToken = { store.cookieAupdToken() },
    refreshWithCookies = { store.refreshTokenWithCookies() },
    cookieJar = { store.cookieJar() },
)

@Composable
fun MainShell(
    client: MeshClient,
    store: LinuxSessionStore,
    profile: JSONObject,
    preview: Boolean,
    registry: LinuxAccountRegistry,
    design: String,
    accent: String,
    onDesignChange: (String) -> Unit,
    onAccentChange: (String) -> Unit,
    onSwitchAccount: (String) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (String) -> Unit,
    onLogout: () -> Unit,
) {
    val items = listOf(
        "schedule" to Words.ScheduleTab.text,
        "marks" to Words.GradesTab.text,
        "homeworks" to "Домашние задания",
        "olympiads" to "Олимпиады",
        "portfolio" to "Портфолио",
        "ranking" to Words.Ranking.text,
        "attendance" to Words.Attendance.text,
        "food" to "Питание",
        "moskvenok" to "Москвёнок",
        "profile" to Words.Profile.text,
        "settings" to Words.Settings.text,
    )

    // Отладочная навигация для скриншотов: MESHFOSS_TAB=marks.
    var tab by remember {
        mutableStateOf(
            System.getenv("MESHFOSS_TAB")?.takeIf { key -> items.any { it.first == key } } ?: "schedule"
        )
    }

    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier.width(230.dp).fillMaxHeight().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(store.studentName ?: "MESHFOSS", style = MaterialTheme.typography.titleLarge)
            Text(
                store.parentName ?: if (preview) "Предпросмотр" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            items.forEach { (key, label) ->
                NavButton(label, tab == key) { tab = key }
            }
            Spacer(Modifier.weight(1f))
            Text(
                "MESHFOSS $MESHFOSS_VERSION · Linux",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceVariant))

        Box(Modifier.weight(1f).fillMaxHeight().padding(20.dp)) {
            when (tab) {
                "schedule" -> ScheduleScreen(client, store)
                "marks" -> MarksScreen(client, store)
                "homeworks" -> HomeworksScreen(client, store)
                "olympiads" -> OlympiadsScreen(client, store)
                "portfolio" -> PortfolioScreen(client, store.personId)
                "ranking" -> RankingScreen(client, store.personId)
                "attendance" -> AttendanceScreen(client, store.studentId, store.personId)
                "food" -> FoodScreen(client, store.personId)
                "moskvenok" -> MoskvenokScreen(store)
                "profile" -> ProfileScreen(profile, store)
                else -> SettingsScreen(
                    store = store,
                    preview = preview,
                    registry = registry,
                    design = design,
                    accent = accent,
                    onDesignChange = onDesignChange,
                    onAccentChange = onAccentChange,
                    onSwitchAccount = onSwitchAccount,
                    onAddAccount = onAddAccount,
                    onRemoveAccount = onRemoveAccount,
                    onLogout = onLogout,
                )
            }
        }
    }
}

@Composable
private fun NavButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            label,
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null) {
    Column {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun EmptyState(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
