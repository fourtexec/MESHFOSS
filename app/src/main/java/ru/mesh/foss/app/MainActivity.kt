@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package ru.mesh.foss.app

import ru.mesh.foss.R
import ru.mesh.foss.core.*
import ru.mesh.foss.data.*
import ru.mesh.foss.data.analytics.Analytics
import ru.mesh.foss.ui.*
import ru.mesh.foss.feature.attendance.*
import ru.mesh.foss.feature.food.*
import ru.mesh.foss.feature.homeworks.*
import ru.mesh.foss.feature.login.*
import ru.mesh.foss.feature.marks.*
import ru.mesh.foss.feature.moskvenok.*
import ru.mesh.foss.feature.olympiads.*
import ru.mesh.foss.feature.portfolio.*
import ru.mesh.foss.feature.profile.*
import ru.mesh.foss.feature.ranking.*
import ru.mesh.foss.feature.schedule.*
import ru.mesh.foss.feature.settings.*

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import android.view.HapticFeedbackConstants
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.mesh.foss.widget.WidgetUpdater

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Analytics.reportLaunch()
        setContent {
            MeshRankerTheme {
                val context = LocalContext.current
                val registry = remember { AccountRegistry(context).also { it.ensureLegacy() } }
                var scope by remember { mutableStateOf(registry.activeScope()) }
                // Смена аккаунта пересоздаёт дерево: у каждого свой SessionStore и кэш.
                key(scope) {
                    AppRoot(
                        store = SessionStore(context, scope),
                        registry = registry,
                        onSwitchAccount = { scope = registry.activeScope() },
                    )
                }
            }
        }
    }
}

@Composable
fun MeshRankerTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("mesh_settings", android.content.Context.MODE_PRIVATE) }
    var themeId by remember { mutableStateOf(prefs.getString("theme_id", AppTheme.DEFAULT_ID) ?: AppTheme.DEFAULT_ID) }
    var themeColors by remember { mutableStateOf(prefs.getString("theme_colors", null)) }
    var design by remember { mutableStateOf(Design.migrate(prefs)) }
    val liquid = design == Design.LIQUID
    val language = UiLanguage.code
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val localized = remember(context, configuration, language) { UiLanguage.context(context) }
    val dark = isSystemInDarkTheme()
    val colors = remember(themeId, themeColors, dark) {
        if (themeId == "dynamic") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                // Material You (динамические цвета) есть только на Android 12+.
                AppTheme.colors(if (dark) AppTheme.DEFAULT_ID else "light", null)
            }
        } else {
            AppTheme.colors(themeId, themeColors)
        }
    }
    // Material 3 Expressive shapes: базовые токены + «увеличенные» выраженные скругления.
    // В «жидком стекле» — крупные концентричные скругления в духе iOS 26; в M3E — выраженные.
    val shapes = remember(liquid) {
        Shapes(
            extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(if (liquid) 20.dp else 16.dp),
            large = androidx.compose.foundation.shape.RoundedCornerShape(if (liquid) 26.dp else 24.dp),
            extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(if (liquid) 34.dp else 32.dp),
            // M3E: выраженные (увеличенные) формы для акцентных поверхностей.
            largeIncreased = androidx.compose.foundation.shape.RoundedCornerShape(if (liquid) 30.dp else 28.dp),
            extraLargeIncreased = androidx.compose.foundation.shape.RoundedCornerShape(if (liquid) 44.dp else 40.dp),
            extraExtraLarge = androidx.compose.foundation.shape.RoundedCornerShape(if (liquid) 56.dp else 52.dp)
        )
    }

    val applyTheme: (String) -> Unit = { id ->
        themeId = id
        prefs.edit().putString("theme_id", id).apply()
        // Перечитываем пользовательские цвета: их могли изменить в настройках.
        themeColors = prefs.getString("theme_colors", null)
    }
    val applyLanguage: (String) -> Unit = { code ->
        UiLanguage.select(code)
        (context.applicationContext as MeshApp).createNotificationChannel()
        prefs.edit().putString("language", code).apply()
    }
    val applyDesign: (String) -> Unit = { value ->
        design = value
        prefs.edit().putString(Design.PREF_KEY, value).apply()
    }

    CompositionLocalProvider(
        LocalContext provides localized,
        androidx.compose.ui.platform.LocalConfiguration provides localized.resources.configuration,
        LocalAppTheme provides applyTheme,
        LocalAppLanguageSetter provides applyLanguage,
        LocalDesign provides design,
        LocalDesignSetter provides applyDesign
    ) {
        // Material 3 Expressive: выраженная тема + expressive motion scheme + выраженные формы.
        MaterialExpressiveTheme(
            colorScheme = colors,
            motionScheme = MotionScheme.expressive(),
            shapes = shapes
        ) {
            if (liquid) {
                LiquidBackdrop(content)
            } else {
                Surface(color = MaterialTheme.colorScheme.background, content = content)
            }
        }
    }
}

@Composable
fun AppRoot(
    store: SessionStore,
    registry: AccountRegistry,
    onSwitchAccount: () -> Unit,
) {
    var token by remember { mutableStateOf(store.token ?: "") }
    var profile by remember { mutableStateOf<JSONObject?>(null) }
    var activeStudentId by remember { mutableStateOf(store.studentId) }
    var activePersonId by remember { mutableStateOf(store.personId) }
    var booting by remember { mutableStateOf(store.token != null && (store.studentId == null || store.personId == null)) }
    var bootError by remember { mutableStateOf<String?>(null) }
    var retryKey by remember { mutableStateOf(0) }
    var loginLoading by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }
    var addingAccount by remember { mutableStateOf(false) }
    var previewSession by remember { mutableStateOf(false) }
    var previewProfile by remember { mutableStateOf<JSONObject?>(null) }
    var screen by remember { mutableStateOf(if (store.token != null) "main" else "login") }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val client = remember {
        MeshClient(
            baseUrl = MeshCore.HOST,
            token = store.token,
            profileId = store.studentId,
            nameCache = store.loadNameCache(),
            onToken = { newToken -> store.token = newToken },
            onName = { id, name -> store.saveName(id, name) },
            cookieToken = { store.cookieAupdToken() },
            refreshWithCookies = { store.refreshTokenWithCookies() },
            cookieJar = { CookieJson.parse(store.authCookies) }
        )
    }
    val previewClient = remember {
        MeshClient(
            baseUrl = MeshCore.HOST,
            token = PreviewMockInterceptor.PREVIEW_TOKEN,
            profileId = PreviewMockInterceptor.PREVIEW_STUDENT_ID,
            previewMode = true
        )
    }

    fun applyProfile(prof: JSONObject): Boolean {
        profile = prof
        val ch = (0 until (prof.optJSONArray("children")?.length() ?: 0))
            .mapNotNull { prof.optJSONArray("children")?.optJSONObject(it) }
        val child = ch.firstOrNull()
        val studentId = child?.optString("id")?.takeIf { it.isNotBlank() }
        val personId = child?.optString("personId")?.takeIf { it.isNotBlank() }
            ?: child?.optString("contingent_guid")?.takeIf { it.isNotBlank() }
        if (studentId != null) {
            activeStudentId = studentId
            store.studentId = studentId
            store.profileId = studentId
            client.profileId = studentId
        }
        if (personId != null) {
            activePersonId = personId
            store.personId = personId
        }
        store.studentName = child?.optString("name")?.takeIf { it.isNotBlank() }
        store.save(
            store.token,
            studentId,
            studentId,
            personId,
            prof.optJSONObject("parent")?.optString("name"),
            child?.optString("name")
        )
        return studentId != null && personId != null
    }

    fun logout() {
        if (previewSession) {
            previewSession = false
            previewProfile = null
            screen = "login"
            return
        }
        store.clear()
        token = ""
        profile = null
        activeStudentId = null
        activePersonId = null
        client.token = null
        client.profileId = null
        screen = "login"
        bootError = null
        booting = false
        loginError = null
    }

    /** Вход в автономный предпросмотр интерфейса (включая Liquid Glass) без аккаунта. */
    fun enterPreview() {
        previewSession = true
        addingAccount = false
        bootError = null
        booting = false
        loginError = null
        screen = "main"
        scope.launch {
            previewProfile = withContext(Dispatchers.IO) {
                runCatching { previewClient.fetchProfile() }.getOrNull()
            }
        }
    }

    /** Экран входа без очистки текущего аккаунта — для добавления ещё одного. */
    fun showLogin(addAccount: Boolean = false) {
        addingAccount = addAccount
        screen = "login"
        bootError = null
        loginError = null
    }

    /**
     * Вход по JSON-кукам (например `mos_cookies.json`): обновляем токен по cookie
     * и создаём отдельный аккаунт со своим токеном, кэшем и куками.
     */
    fun loginWithCookies(raw: String) {
        loginLoading = true
        loginError = null
        scope.launch {
            try {
                val jar = CookieJson.parse(raw)
                if (jar.isEmpty()) {
                    loginError = Words.CookiesInvalid.text
                    return@launch
                }
                val refreshed = withContext(Dispatchers.IO) { CookieRefresh.refresh(jar) }
                    ?: throw MeshCore.MeshError(Words.CookiesSignInFailed.text, "cookies")
                val rotatedJar = CookieJson.parse(org.json.JSONObject(refreshed.jar).toString())
                    .ifEmpty { jar }
                val freshCookieJson = org.json.JSONObject(rotatedJar as Map<*, *>).toString()
                client.token = refreshed.token
                val result = withContext(Dispatchers.IO) { client.signIn(refreshed.token) }
                val tokenValue = result.optString("token", refreshed.token)
                val prof = result.optJSONObject("profile")
                    ?: withContext(Dispatchers.IO) { client.fetchProfile() }
                val children = (0 until (prof.optJSONArray("children")?.length() ?: 0))
                    .mapNotNull { prof.optJSONArray("children")?.optJSONObject(it) }
                val child = children.firstOrNull()
                val studentId = child?.optString("id")?.takeIf { it.isNotBlank() }
                val personId = child?.optString("personId")?.takeIf { it.isNotBlank() }
                    ?: child?.optString("contingent_guid")?.takeIf { it.isNotBlank() }
                if (studentId == null || personId == null) {
                    throw MeshCore.MeshError(Words.NoStudentFoundSignInAsAParent.text, "no-student")
                }
                val id = CookieJson.accountKey(freshCookieJson)
                val label = jar["user_login"]?.takeIf { it.isNotBlank() }
                    ?: jar["login"]?.takeIf { it.isNotBlank() }
                    ?: jar["obr_id"]?.takeIf { it.isNotBlank() }
                    ?: id.take(8)
                val accountStore = SessionStore(context, AccountRegistry.scopeFor(id))
                accountStore.authCookies = freshCookieJson
                accountStore.save(
                    tokenValue,
                    studentId,
                    studentId,
                    personId,
                    prof.optJSONObject("parent")?.optString("parentName")
                        ?: prof.optJSONObject("parent")?.optString("name"),
                    child.optString("name"),
                )
                registry.add(id, label)
                onSwitchAccount()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loginError = Words.CookiesSignInFailed.text
                MeshLog.error("AUTH", e)
            } finally {
                if (isActive) loginLoading = false
            }
        }
    }

    // Проверка обновлений на GitHub Releases: не чаще одного раза в 15 минут.
    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        if (now - store.lastUpdateCheck < UpdateChecker.CHECK_INTERVAL_MS) return@LaunchedEffect
        store.lastUpdateCheck = now
        val found = withContext(Dispatchers.IO) { UpdateChecker.check(context) }
        if (found != null) updateInfo = found
    }

    // При каждом старте приложения сначала добираем профиль. Если id ученика ещё нет,
    // экран рейтинга не показываем — иначе первый запрос уходит с пустым personId и МЭШ отвечает 400.
    LaunchedEffect(store.token, retryKey) {
        val savedToken = store.token
        if (savedToken.isNullOrBlank()) {
            screen = "login"
            booting = false
            return@LaunchedEffect
        }
        client.token = savedToken
        client.profileId = store.studentId
        val hasIds = !store.studentId.isNullOrBlank() && !store.personId.isNullOrBlank()
        if (!hasIds) {
            booting = true
            bootError = null
        }
        try {
            val prof = withContext(Dispatchers.IO) { client.fetchProfile() }
            if (!applyProfile(prof)) {
                bootError = Words.NoStudentInThisProfileSignInAgain.text
            } else {
                bootError = null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val meshError = e as? MeshCore.MeshError
            if (meshError?.code == "unauthorized") {
                // Токен устарел: уходим на экран входа, но куки НЕ чистим —
                // QR-панель восстановит по ним сессию без повторного QR.
                screen = "login"
                booting = false
                bootError = null
                return@LaunchedEffect
            }
            if (!hasIds) bootError = MeshCore.describeError(e)
        } finally {
            if (isActive) booting = false
        }
    }

    LaunchedEffect(token, activeStudentId, activePersonId, previewSession) {
        if (!previewSession && token.isNotBlank() && activeStudentId != null && activePersonId != null) {
            WidgetUpdater.refresh(
                context = context,
                client = client,
                store = store,
                studentId = activeStudentId,
                personId = activePersonId,
            )
        }
    }

    updateInfo?.let { info ->
        AlertDialog(
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.dialogGlass(),
            containerColor = Color.Transparent,
            onDismissRequest = { updateInfo = null },
            title = { Text(Words.UpdateAvailable.text) },
            text = {
                Text(
                    Words.UpdateVersionAvailable(info.versionName)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        updateInfo = null
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)))
                        }
                    }
                ) {
                    Text(Words.Download.text)
                }
            },
            dismissButton = {
                TextButton(onClick = { updateInfo = null }) {
                    Text(Words.Later.text)
                }
            }
        )
    }

    when {
        screen == "login" -> LoginScreen(
            onLogin = { rawToken ->
                loginLoading = true
                loginError = null
                scope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) { client.signIn(rawToken) }
                        val tokenValue = result.optString("token", rawToken)
                        val prof = result.optJSONObject("profile")
                            ?: withContext(Dispatchers.IO) { client.fetchProfile() }
                        store.token = tokenValue
                        client.token = tokenValue
                        token = tokenValue
                        if (!applyProfile(prof)) {
                            throw MeshCore.MeshError(
                                Words.NoStudentFoundSignInAsAParent.text,
                                "no-student"
                            )
                        }
                        bootError = null
                        addingAccount = false
                        screen = "main"
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        loginError = MeshCore.describeError(e)
                    } finally {
                        if (isActive) loginLoading = false
                    }
                }
            },
            loading = loginLoading,
            error = loginError,
            onLoginCookies = { raw -> loginWithCookies(raw) },
            onPreview = { enterPreview() },
            restoreSession = !addingAccount
        )

        !previewSession && booting -> BootScreen()

        !previewSession && bootError != null && (activePersonId == null || activeStudentId == null) -> BootErrorScreen(
            message = bootError ?: Words.CouldNotLoadProfile.text,
            onRetry = { retryKey++ },
            onLogout = { logout() }
        )

        else -> MainScaffold(
            store = store,
            client = if (previewSession) previewClient else client,
            profile = if (previewSession) previewProfile else profile,
            personId = if (previewSession) PreviewMockInterceptor.PREVIEW_PERSON_ID else activePersonId,
            studentId = if (previewSession) PreviewMockInterceptor.PREVIEW_STUDENT_ID else activeStudentId,
            registry = registry,
            isPreview = previewSession,
            onLogout = { logout() },
            onAddAccount = { showLogin(addAccount = true) },
            onSwitchAccount = onSwitchAccount
        )
    }
}

@Composable
fun BootScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // M3E: выраженный загрузчик в контейнере (shape-morphing) + spring-движение.
        ShapedPainterIcon(
            iconRes = R.drawable.ic_launcher_foreground,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            size = 76.dp,
        )
        Spacer(Modifier.height(20.dp))
        ExpressiveLoading()
        Spacer(Modifier.height(16.dp))
        Text(Words.LoadingMeshProfile.text)
    }
}

@Composable
fun BootErrorScreen(message: String, onRetry: () -> Unit, onLogout: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(Words.CouldNotOpenProfile.text, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(message, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(16.dp))
        GlassButton(onClick = onRetry) { Text(Words.Retry.text) }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onLogout) { Text(Words.SignInAgain.text) }
    }
}

/** Состояние экрана для истории кнопки/жеста «назад». */
private data class NavState(
    val tab: String,
    val rankingSubjectId: String? = null,
    val marksSubjectId: String? = null,
    val marksSubjectName: String? = null,
    val target: HomeworkTarget? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    store: SessionStore,
    client: MeshClient,
    profile: JSONObject?,
    personId: String?,
    studentId: String?,
    registry: AccountRegistry,
    isPreview: Boolean = false,
    onLogout: () -> Unit,
    onAddAccount: () -> Unit,
    onSwitchAccount: () -> Unit,
) {
    var currentTab by remember { mutableStateOf("ranking") }
    var olympiadAttemptOpen by remember { mutableStateOf(false) }
    val hapticView = LocalView.current
    // Вибрация при нажатиях: общий переключатель в Настройках (mesh_settings),
    // читается при каждом событии — применяется сразу после переключения.
    val hapticContext = LocalContext.current
    val hapticPrefs = remember(hapticContext) {
        hapticContext.getSharedPreferences("mesh_settings", android.content.Context.MODE_PRIVATE)
    }
    fun hapticTap() {
        if (hapticPrefs.getBoolean("haptics_enabled", true)) {
            hapticView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
    var rankingSubjectId by remember { mutableStateOf<String?>(null) }
    var marksSubjectId by remember { mutableStateOf<String?>(null) }
    var marksSubjectName by remember { mutableStateOf<String?>(null) }
    var homeworkTarget by remember { mutableStateOf<HomeworkTarget?>(null) }
    var showMore by remember { mutableStateOf(false) }
    var showAccounts by remember { mutableStateOf(false) }
    var accountsVersion by remember { mutableIntStateOf(0) }
    var editNav by remember { mutableStateOf(false) }
    var navLayout by remember { mutableStateOf(NavTabs.load(hapticContext)) }
    fun applyNav(next: NavLayout) {
        val clean = NavTabs.sanitize(next.bottom, next.more)
        navLayout = clean
        NavTabs.save(hapticContext, clean)
    }
    val backStack = remember { mutableStateListOf<NavState>() }

    fun currentState() = NavState(
        tab = currentTab,
        rankingSubjectId = rankingSubjectId,
        marksSubjectId = marksSubjectId,
        marksSubjectName = marksSubjectName,
        target = homeworkTarget
    )

    fun navigateTo(next: NavState) {
        if (next == currentState()) return
        MeshLog.log("NAV", "${currentTab} -> ${next.tab}")
        backStack.add(currentState())
        currentTab = next.tab
        rankingSubjectId = next.rankingSubjectId
        marksSubjectId = next.marksSubjectId
        marksSubjectName = next.marksSubjectName
        homeworkTarget = next.target
    }

    val hasContext = backStack.isNotEmpty() || rankingSubjectId != null ||
        marksSubjectId != null || homeworkTarget != null

    // Жест/кнопка «назад» сначала проходят по истории экранов, а не сворачивают приложение.
    BackHandler(enabled = hasContext) {
        hapticTap()
        if (backStack.isNotEmpty()) {
            val previous = backStack.removeAt(backStack.lastIndex)
            currentTab = previous.tab
            rankingSubjectId = previous.rankingSubjectId
            marksSubjectId = previous.marksSubjectId
            marksSubjectName = previous.marksSubjectName
            homeworkTarget = previous.target
        } else {
            rankingSubjectId = null
            marksSubjectId = null
            marksSubjectName = null
            homeworkTarget = null
        }
    }

    val screenTitle = when (currentTab) {
        "ranking" -> Words.Ranking.text
        "marks" -> if (marksSubjectName.isNullOrBlank()) Words.GradesTab.text else "${Words.GradesTab.text} · $marksSubjectName"
        "homeworks" -> Words.HomeworkLabel.text
        "schedule" -> Words.Schedule.text
        "attendance" -> Words.Attendance.text
        "moskvenok" -> Words.Moskvenok.text
        "olympiads" -> Words.Olympiads.text
        "portfolio" -> Words.Portfolio.text
        "food" -> Words.MealsAndBalance.text
        "settings" -> Words.Settings.text
        else -> Words.MeshRanking.text
    }

    val design = LocalDesign.current
    val liquid = design == Design.LIQUID
    // На планшете/в альбомной ориентации нижняя панель переезжает влево:
    // так контент получает всю высоту экрана, а навигация остаётся под рукой.
    val sideNav = NavigationMode.useSideRail(LocalConfiguration.current.orientation)
    // Плавающий M3E-док живёт поверх контента, как UnifiedBottomBar в owenclave:
    // в Scaffold.bottomBar он оставлял широкую непрозрачную полосу снизу.
    val plainDock = !sideNav && !liquid
    val dockClearance = 96.dp
    // Состав панели редактируется в «Ещё». По умолчанию — четыре частых раздела;
    // панель всегда содержит не больше четырёх вкладок + «Ещё». Благодаря
    // weight(1f) в таб-барах меньшее число вкладок распределяется поровну.
    val navItems = navLayout.bottom.map { key ->
        Triple(key, NavTabs.label(key), NavTabs.icon(key))
    } + Triple("more", Words.More.text, R.drawable.ic_nav_more)
    val barItems = navItems.map { (key, label, iconRes) ->
        BarNavItem(key, label, painterResource(iconRes))
    }
    val bottomSelected = when {
        showMore -> "more"
        navLayout.bottom.contains(currentTab) -> currentTab
        else -> "more"
    }
    fun onBottomSelect(key: String) {
        if (key == "more") {
            showMore = true
        } else {
            showMore = false
            navigateTo(NavState(tab = key))
        }
    }
    val topActions: @Composable RowScope.() -> Unit = {
        if (isPreview) {
            TextButton(onClick = onLogout) {
                Text("✕ ${Words.PreviewMode.text}", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (currentTab == "marks" && marksSubjectId != null) {
            TextButton(
                onClick = {
                    navigateTo(NavState(tab = "ranking", rankingSubjectId = marksSubjectId))
                }
            ) {
                Text(Words.Ranking.text)
            }
        }
        IconButton(onClick = { navigateTo(NavState(tab = "settings")) }) {
            Icon(
                painter = painterResource(R.drawable.ic_settings),
                contentDescription = Words.SettingsAndProfile.text
            )
        }
    }
    Row(Modifier.fillMaxSize()) {
        if (sideNav) {
            AppSideNavigation(
                items = barItems,
                selected = bottomSelected,
                liquid = liquid,
                onSelect = { key ->
                    hapticTap()
                    onBottomSelect(key)
                }
            )
        }
    Scaffold(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val downEvent = awaitPointerEvent(PointerEventPass.Final)
                    if (downEvent.type != PointerEventType.Press) continue
                    val downPos = downEvent.changes.firstOrNull()?.position ?: continue
                    var isTap = true
                    var consumed = downEvent.changes.any { it.isConsumed }
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        when (event.type) {
                            PointerEventType.Release -> {
                                if (isTap && (consumed || event.changes.any { it.isConsumed })) {
                                    hapticTap()
                                }
                                break
                            }
                            PointerEventType.Move -> {
                                val pos = event.changes.firstOrNull()?.position
                                if (pos != null && (pos - downPos).getDistance() > 24f) {
                                    isTap = false
                                }
                                if (event.changes.any { it.isConsumed }) consumed = true
                            }
                            else -> {}
                        }
                    }
                }
            }
        },
        containerColor = if (liquid) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            // Экран результата олимпиады рисует собственный top bar.
            // Второй bar из основного Scaffold давал двойную полосу «Результаты».
            // Нулевой Spacer оставляет topBar непустым, иначе Scaffold добавит
            // ещё один status-bar inset под вложенный экран.
            if (currentTab == "olympiads" && olympiadAttemptOpen) {
                Spacer(Modifier.height(0.dp))
                return@Scaffold
            }
            if (liquid) {
                LiquidTopBar(screenTitle, topActions)
                return@Scaffold
            }
            TopAppBar(
                title = {
                    Text(
                        screenTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = topActions
            )
        },
        bottomBar = {
            if (!sideNav && liquid) {
                LiquidTabBar(
                    items = barItems,
                    selected = bottomSelected,
                    onSelect = ::onBottomSelect
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = currentTab == "schedule",
                enter = scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.6f) +
                    fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = scaleOut(MaterialTheme.motionScheme.defaultSpatialSpec(), targetScale = 0.6f) +
                    fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec())
            ) {
                ExtendedFloatingActionButton(
                    modifier = when {
                        liquid -> Modifier.liquidChromeGlass(Liquid.ButtonShape, tint = MaterialTheme.colorScheme.primary, elevation = 14.dp)
                        plainDock -> Modifier.padding(bottom = dockClearance)
                        else -> Modifier
                    },
                    containerColor = if (liquid) Color.Transparent else FloatingActionButtonDefaults.containerColor,
                    contentColor = if (liquid) MaterialTheme.colorScheme.onBackground else contentColorFor(FloatingActionButtonDefaults.containerColor),
                    elevation = if (liquid) FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp) else FloatingActionButtonDefaults.elevation(),
                    shape = if (liquid) Liquid.ButtonShape else FloatingActionButtonDefaults.extendedFabShape,
                    text = { Text(Words.Meals.text) },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_nav_food),
                            contentDescription = null
                        )
                    },
                    onClick = { navigateTo(NavState(tab = "food")) }
                )
            }
        }
    ) { padding ->
        val layoutDir = LocalLayoutDirection.current
        val bottomInset = padding.calculateBottomPadding()
        // Контент рисуется под плавающей навигацией (Liquid и M3E-док), чтобы
        // снизу не оставалось непрозрачной полосы. Место под панель добавляем
        // в contentPadding списков — тогда последние строки можно доскроллить
        // целиком выше дока.
        val floatingChrome = !sideNav
        val bodyPadding = if (floatingChrome) {
            PaddingValues(
                start = padding.calculateStartPadding(layoutDir),
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(layoutDir),
                bottom = 0.dp
            )
        } else {
            padding
        }
        val bottomContentPadding = when {
            liquid && floatingChrome -> bottomInset
            plainDock -> bottomInset + dockClearance
            else -> 0.dp
        }
        CompositionLocalProvider(
            LocalLiquidBottomPadding provides bottomContentPadding
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidContentLayer()
                    .padding(bodyPadding)
            ) {
            val motion = MaterialTheme.motionScheme
            // Порядок анимации должен совпадать с реальной панелью, а не с
            // исходным списком: вкладки можно переставлять в «Ещё».
            val tabOrder = navLayout.bottom + "more"
            fun tabIndex(key: String): Int =
                tabOrder.indexOf(key).let { if (it >= 0) it else Int.MAX_VALUE }
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    val forward = tabIndex(targetState) >= tabIndex(initialState)
                    val slide = motion.defaultSpatialSpec<IntOffset>()
                    val fade = motion.defaultEffectsSpec<Float>()
                    val scale = motion.defaultSpatialSpec<Float>()
                    val enterX: (Int) -> Int = { w -> (if (forward) w else -w) / 4 }
                    val exitX: (Int) -> Int = { w -> (if (forward) -w else w) / 4 }
                    (
                        slideInHorizontally(animationSpec = slide, initialOffsetX = enterX) +
                            fadeIn(animationSpec = fade) +
                            scaleIn(animationSpec = scale, initialScale = 0.96f)
                    ) togetherWith (
                        slideOutHorizontally(animationSpec = slide, targetOffsetX = exitX) +
                            fadeOut(animationSpec = fade) +
                            scaleOut(animationSpec = scale, targetScale = 0.96f)
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                when (tab) {
                    "ranking" -> RankingScreen(
                        store,
                        client,
                        personId,
                        onLogout,
                        selectedSubjectId = rankingSubjectId,
                        onSubjectChange = { rankingSubjectId = it }
                    )
                    "marks" -> MarksScreen(
                        store,
                        client,
                        studentId,
                        personId = personId,
                        subjectId = marksSubjectId,
                        onOpenSubject = { id, name ->
                            if (id.isNotBlank()) {
                                navigateTo(
                                    NavState(
                                        tab = "marks",
                                        marksSubjectId = id,
                                        marksSubjectName = name
                                    )
                                )
                            }
                        }
                    )
                    "homeworks" -> HomeworksScreen(
                        store,
                        client,
                        studentId,
                        personId = personId,
                        target = homeworkTarget,
                        onTargetConsumed = { homeworkTarget = null }
                    )
                    "schedule" -> ScheduleScreen(
                        store,
                        client,
                        studentId,
                        personId = personId,
                        onHomeworkClick = { navigateTo(NavState(tab = "homeworks", target = it)) },
                        onFoodClick = { navigateTo(NavState(tab = "food")) }
                    )
                    "attendance" -> AttendanceScreen(client, studentId, personId)
                    "moskvenok" -> MoskvenokScreen(store)
                    "olympiads" -> OlympiadScreen(
                        client = client,
                        onAttemptOpenChanged = { olympiadAttemptOpen = it },
                    )
                    "portfolio" -> PortfolioScreen(client, personId)
                    "food" -> FoodScreen(store, client, personId)
                    "settings" -> SettingsScreen(store, client, profile, onLogout)
                }
            }
            if (plainDock) {
                MeshFloatingDock(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = bottomInset + 24.dp),
                    items = navItems,
                    selected = bottomSelected,
                    onSelect = ::onBottomSelect
                )
            }
        }
        }
    }
    }

    if (showMore) {
        val moreSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sheetShape = RoundedCornerShape(32.dp)
        ModalBottomSheet(
            onDismissRequest = {
                showMore = false
                editNav = false
            },
            sheetState = moreSheetState,
            shape = sheetShape,
            modifier = Modifier,
            containerColor = if (liquid) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            contentWindowInsets = if (liquid) {
                { WindowInsets(0, 0, 0, 0) }
            } else {
                { BottomSheetDefaults.modalWindowInsets }
            },
            dragHandle = if (liquid) null else {
                {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f))
                        )
                    }
                }
            },
        ) {
            LiquidModalScope {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (liquid) {
                                Modifier
                                    .navigationBarsPadding()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .dialogGlass(sheetShape)
                            } else {
                                Modifier.padding(horizontal = 14.dp)
                            }
                        )
                        .animateContentSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (liquid) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.44f))
                            )
                        }
                    }
                    val motion = MaterialTheme.motionScheme
                    AnimatedContent(
                        targetState = editNav,
                        transitionSpec = {
                            (
                                slideInHorizontally(animationSpec = motion.defaultSpatialSpec<IntOffset>()) { it / 6 } +
                                    fadeIn(animationSpec = motion.defaultEffectsSpec<Float>())
                            ) togetherWith (
                                slideOutHorizontally(animationSpec = motion.defaultSpatialSpec<IntOffset>()) { -it / 6 } +
                                    fadeOut(animationSpec = motion.defaultEffectsSpec<Float>())
                            )
                        },
                        label = "moreSheetMode"
                    ) { editing ->
                        if (editing) {
                            NavEditor(
                                layout = navLayout,
                                onChange = { applyNav(it) },
                                onDone = { editNav = false },
                            )
                        } else {
                            MoreSheetContent(
                                keys = navLayout.more,
                                onAccounts = { showAccounts = true },
                                onEditTabs = { editNav = true },
                                onOpen = { key ->
                                    showMore = false
                                    editNav = false
                                    navigateTo(NavState(tab = key))
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAccounts) {
        val list = remember(accountsVersion) { registry.accounts() }
        val active = registry.activeId()
        AlertDialog(
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.dialogGlass(),
            containerColor = Color.Transparent,
            onDismissRequest = { showAccounts = false },
            title = { Text(Words.Accounts.text) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (list.isEmpty()) {
                        Text(
                            Words.NoAccountsYet.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    list.forEach { account ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                account.label + if (account.id == active) " •" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (account.id != active) {
                                TextButton(onClick = {
                                    registry.setActive(account.id)
                                    showAccounts = false
                                    onSwitchAccount()
                                }) {
                                    Text(Words.SwitchAccount.text)
                                }
                            }
                            IconButton(onClick = {
                                registry.remove(account.id)
                                if (account.id == active) {
                                    showAccounts = false
                                    onSwitchAccount()
                                } else {
                                    accountsVersion++
                                }
                            }) {
                                Text("×", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAccounts = false
                    onAddAccount()
                }) {
                    Text(Words.AddAccount.text)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccounts = false }) { Text(Words.Close.text) }
            }
        )
    }
}

/**
 * Боковая навигация для альбомной ориентации. M3E использует стандартный
 * `NavigationRail`, Liquid — стеклянный рельс без blur-подложки M3E.
 */
@Composable
private fun AppSideNavigation(
    items: List<BarNavItem>,
    selected: String,
    liquid: Boolean,
    onSelect: (String) -> Unit,
) {
    if (liquid) {
        LiquidNavRail(items = items, selected = selected, onSelect = onSelect)
        return
    }
    NavigationRail(
        modifier = Modifier.fillMaxHeight(),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        items.forEach { item ->
            NavigationRailItem(
                selected = item.key == selected,
                onClick = { onSelect(item.key) },
                icon = {
                    Icon(
                        painter = item.icon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        item.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                alwaysShowLabel = true
            )
        }
    }
}

@Composable
private fun MeshFloatingDock(
    items: List<Triple<String, String, Int>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    // toShape() is @Composable in material3 — вызываем один раз в теле композабла.
    val selectedShape = MaterialShapes.Cookie9Sided.toShape()
    val selectedIndex = items.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val itemStep = 48.dp + 2.dp
    val indicatorOffset by animateDpAsState(
        targetValue = itemStep * selectedIndex,
        animationSpec = motion.defaultSpatialSpec<Dp>(),
        label = "dockIndicator"
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(32.dp),
        color = scheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp
    ) {
        Box(Modifier.padding(8.dp)) {
            // M3E-индикатор переезжает между вкладками, как в expressive navigation.
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .size(48.dp)
                    .clip(selectedShape)
                    .background(scheme.primaryContainer)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (key, label, iconRes) ->
                    val content by animateColorAsState(
                        targetValue = if (key == selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        animationSpec = motion.defaultEffectsSpec<Color>(),
                        label = "dockItemContent"
                    )
                    Surface(
                        onClick = { onSelect(key) },
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = Color.Transparent,
                        contentColor = content
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = label,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreSheetContent(
    keys: List<String>,
    onAccounts: () -> Unit,
    onEditTabs: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val liquid = LocalDesign.current == Design.LIQUID
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = Words.More.text,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 10.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassTonalButton(
                onClick = onAccounts,
                modifier = Modifier.weight(1f)
            ) {
                Text("◉")
                Spacer(Modifier.width(6.dp))
                Text(Words.Accounts.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            GlassTonalButton(
                onClick = onEditTabs,
                modifier = Modifier.weight(1f)
            ) {
                Text("✎")
                Spacer(Modifier.width(6.dp))
                Text(Words.EditTabs.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(14.dp))
        keys.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { key ->
                    MoreTabTile(
                        label = NavTabs.label(key),
                        iconRes = NavTabs.icon(key),
                        modifier = Modifier.weight(1f)
                    ) { onOpen(key) }
                }
                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun MoreTabTile(
    label: String,
    iconRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val liquid = LocalDesign.current == Design.LIQUID
    if (liquid) {
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ShapedPainterIcon(
                    iconRes = iconRes,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    size = 44.dp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun LoginScreen(
    onLogin: (String) -> Unit,
    loading: Boolean,
    error: String?,
    onLoginCookies: (String) -> Unit,
    onPreview: () -> Unit = {},
    restoreSession: Boolean = true,
) {
    var tokenInput by remember { mutableStateOf("") }
    var experimental by remember { mutableStateOf(false) }
    var qrLink by remember { mutableStateOf<String?>(null) }
    var cookieJson by remember { mutableStateOf("") }
    val context = LocalContext.current
    val cookieFile = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { cookieJson = it }
        }
    }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val url = MeshCore.loginUrl()
    val webLogin = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val token = result.data?.getStringExtra(SchoolLoginActivity.EXTRA_TOKEN)
            if (!token.isNullOrBlank()) onLogin(token)
        }
    }
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.align(Alignment.End)) { LanguagePicker() }
        // M3E: фирменный знак в полигональной форме — первое, что видит пользователь.
        ShapedPainterIcon(
            iconRes = R.drawable.ic_launcher_foreground,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            size = 88.dp,
        )
        Spacer(Modifier.height(18.dp))
        Text(
            Words.SignInToMesh.text,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(12.dp))

        // Основной и единственный видимый способ входа — одноразовая QR-ссылка.
        // Панель сама чинит устаревший токен по сохранённым кукам.
        QrLoginPanel(
        onLogin = onLogin,
        loading = loading,
        onLink = { qrLink = it },
        restoreSession = restoreSession,
    )

        Spacer(Modifier.height(12.dp))
        val liquid = LocalDesign.current == Design.LIQUID
        GlassOutlinedButton(
            onClick = onPreview,
            enabled = !loading,
            shape = if (liquid) Liquid.ButtonShape else MaterialTheme.shapes.extraLarge,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Text(Words.PreviewWithoutSignIn.text, style = MaterialTheme.typography.titleSmall)
        }

        Spacer(Modifier.height(12.dp))
        // Остальные способы спрятаны за красной кнопкой инструментов.
        GlassButton(
            onClick = { experimental = true },
            enabled = !loading,
            shape = if (liquid) Liquid.ButtonShape else MaterialTheme.shapes.extraLarge,
            tint = MaterialTheme.colorScheme.error,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_tools),
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(Words.ExperimentalSignInMethods.text, style = MaterialTheme.typography.titleSmall)
        }

        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }

    if (experimental) {
        AlertDialog(
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.dialogGlass(),
            containerColor = Color.Transparent,
            onDismissRequest = { experimental = false },
            title = { Text(Words.ExperimentalSignInMethods.text) },
            text = {
                LiquidModalScope {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        // Вход по cookie JSON (например mos_cookies.json) — experimental.
                        Text(
                            Words.SignInWithCookiesJson.text,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Words.CookiesJsonHint.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassOutlinedButton(onClick = { cookieFile.launch("*/*") }) {
                                Text(Words.PickCookiesFile.text)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = cookieJson,
                            onValueChange = { cookieJson = it },
                            label = { Text(Words.PasteCookiesJson.text) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                        Spacer(Modifier.height(6.dp))
                        GlassButton(
                            onClick = {
                                val value = cookieJson.trim()
                                if (value.isNotBlank()) {
                                    onLoginCookies(value)
                                    experimental = false
                                }
                            },
                            enabled = !loading && cookieJson.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(Words.SignInWithCookiesJson.text)
                        }
                        HorizontalDivider(Modifier.padding(vertical = 16.dp))
                        Text(
                            Words.ExperimentalSignInWarning.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        // На горизонтальном экране QR уже показан рядом со ссылкой.
                        if (!landscape) {
                            qrLink?.let { link ->
                                Text(
                                    Words.QrLinkCodeHint.text,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(Modifier.height(4.dp))
                                QrCodeImage(link, size = 160.dp)
                                Spacer(Modifier.height(18.dp))
                            }
                        }
                        Text(
                            Words.SignInOnTheMeshWebsite.text,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Words.SignInAtSchoolMosRuThisWindow.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        GlassOutlinedButton(
                            onClick = {
                                experimental = false
                                webLogin.launch(Intent(context, SchoolLoginActivity::class.java))
                            },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(Words.OpenSchoolMosRu.text)
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            Words.EnterATokenManually.text,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = Words.Open(url),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        )
                        Text(
                            Words.CopyTheTokenFromThePageAndPaste.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = { tokenInput = it },
                            label = { Text(Words.MeshToken.text) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                        Spacer(Modifier.height(10.dp))
                        GlassButton(
                            onClick = {
                                experimental = false
                                onLogin(tokenInput)
                            },
                            enabled = !loading && tokenInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (loading) LoadingIndicator(modifier = Modifier.size(20.dp))
                            else Text(Words.SignInWithToken.text)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { experimental = false }) {
                    Text(Words.Close.text)
                }
            }
        )
    }
}
