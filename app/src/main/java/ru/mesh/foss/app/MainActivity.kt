@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package ru.mesh.foss.app

import ru.mesh.foss.R
import ru.mesh.foss.core.*
import ru.mesh.foss.data.*
import ru.mesh.foss.ui.*
import ru.mesh.foss.feature.attendance.*
import ru.mesh.foss.feature.food.*
import ru.mesh.foss.feature.homeworks.*
import ru.mesh.foss.feature.login.*
import ru.mesh.foss.feature.dashboard.DashboardScreen
import ru.mesh.foss.feature.services.SchoolServicesScreen
import ru.mesh.foss.feature.marks.*
import ru.mesh.foss.feature.moskvenok.*
import ru.mesh.foss.feature.olympiads.*
import ru.mesh.foss.feature.portfolio.*
import ru.mesh.foss.feature.profile.*
import ru.mesh.foss.feature.ranking.*
import ru.mesh.foss.feature.schedule.*
import ru.mesh.foss.feature.settings.*

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import android.view.HapticFeedbackConstants
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
        setContent {
            MeshRankerTheme {
                val context = LocalContext.current
                val registry = remember { AccountRegistry(context).also { it.ensureLegacy() } }
                val store = remember(context, registry) { SessionStore(context, registry.activeScope()) }
                AppRoot(store)
            }
        }
    }
}

@Composable
fun MeshRankerTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("mesh_settings", android.content.Context.MODE_PRIVATE) }
    var savedTheme by remember { mutableStateOf(prefs.getString("theme_id", null)) }
    var themeColors by remember { mutableStateOf(prefs.getString("theme_colors", null)) }
    var design by remember { mutableStateOf(Design.migrate(prefs)) }
    var appearance by remember(prefs) { mutableStateOf(Appearance.load(prefs)) }
    val themeId = AppTheme.resolvedId(savedTheme, design)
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
            AppTheme.colors(themeId, themeColors, dark)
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
        savedTheme = id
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
        LocalAppearance provides appearance,
        LocalChangeAppearance provides { transform ->
            appearance = transform(appearance).sanitized().also { it.save(prefs) }
        },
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
                LiquidBackdrop(background = { AppearanceBackdrop() }) { AppearanceLayers { DiaryRefresh(content) } }
            } else {
                Surface(color = MaterialTheme.colorScheme.background) { AppearanceLayers { DiaryRefresh(content) } }
            }
        }
    }
}

@Composable
fun AppRoot(
    store: SessionStore,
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
            offlineDiary = store.offlineDiary,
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
        if (studentId != null && store.studentId?.let { it != studentId } == true) {
            store.clearStudentData()
            client.nameCache.clear()
        }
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
        client.nameCache.clear()
        MarkAlertsWorker.schedule(context, store)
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

    LaunchedEffect(store) { MarkAlertsWorker.schedule(context, store) }

    // Проверка обновлений на GitHub Releases: не чаще одного раза в 15 минут.
    LaunchedEffect(Unit) {
        if (!context.getSharedPreferences("mesh_settings", android.content.Context.MODE_PRIVATE)
                .getBoolean("auto_check_releases", true)) return@LaunchedEffect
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
            store = store,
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
            onPreview = { enterPreview() },
            restoreSession = true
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
            isPreview = previewSession,
            onLogout = { logout() }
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
    val target: HomeworkTarget? = null,
    val service: String? = null,
    val scheduleDate: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    store: SessionStore,
    client: MeshClient,
    profile: JSONObject?,
    personId: String?,
    studentId: String?,
    isPreview: Boolean = false,
    onLogout: () -> Unit,
) {
    val activeChild = remember(profile, studentId) {
        val children = profile?.optJSONArray("children")
        (0 until (children?.length() ?: 0)).asSequence().mapNotNull { children?.optJSONObject(it) }
            .firstOrNull { it.optString("id") == studentId }
            ?: profile?.optJSONObject("defaultChild")?.takeIf { it.optString("id") == studentId }
    }
    val startTab = LocalAppearance.current.startTab
    var currentTab by remember { mutableStateOf(startTab) }
    var scheduleDate by remember { mutableStateOf<String?>(null) }
    var serviceTarget by remember { mutableStateOf<String?>(null) }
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
        target = homeworkTarget,
        service = serviceTarget,
        scheduleDate = scheduleDate,
    )

    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun navigateTo(next: NavState) {
        if (next == currentState()) return
        focus.clearFocus(force = true)
        keyboard?.hide()
        MeshLog.log("NAV", "${currentTab} -> ${next.tab}")
        backStack.add(currentState())
        currentTab = next.tab
        rankingSubjectId = next.rankingSubjectId
        marksSubjectId = next.marksSubjectId
        marksSubjectName = next.marksSubjectName
        serviceTarget = next.service
        scheduleDate = next.scheduleDate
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
            serviceTarget = previous.service
            scheduleDate = previous.scheduleDate
            homeworkTarget = previous.target
        } else {
            rankingSubjectId = null
            marksSubjectId = null
            marksSubjectName = null
            serviceTarget = null
            scheduleDate = null
            homeworkTarget = null
        }
    }

    val offline = client.offlineDiary?.showingSavedData?.collectAsState()?.value == true
    val tabTitle = when (currentTab) {
        "dashboard", "search" -> NavTabs.label(currentTab)
        "ranking" -> Words.Ranking.text
        "marks" -> if (marksSubjectName.isNullOrBlank()) Words.GradesTab.text else "${Words.GradesTab.text} · $marksSubjectName"
        "homeworks" -> Words.HomeworkLabel.text
        "schedule" -> Words.Schedule.text
        "attendance" -> Words.Attendance.text
        "moskvenok" -> Words.Moskvenok.text
        "olympiads" -> Words.Olympiads.text
        "services" -> Words.ServicesShort.text
        "portfolio" -> Words.Portfolio.text
        "food" -> Words.MealsAndBalance.text
        "settings" -> Words.Settings.text
        else -> Words.MeshRanking.text
    }

    val screenTitle = if (offline) "$tabTitle · ${Words.Offline.text}" else tabTitle

    val design = LocalDesign.current
    val liquid = design == Design.LIQUID
    // На планшете/в альбомной ориентации нижняя панель переезжает влево:
    // так контент получает всю высоту экрана, а навигация остаётся под рукой.
    val sideNav = NavigationMode.useSideRail(LocalConfiguration.current.orientation)
    // Плавающий M3E-док живёт поверх контента, как UnifiedBottomBar в owenclave:
    // в Scaffold.bottomBar он оставлял широкую непрозрачную полосу снизу.
    val plainDock = !sideNav && !liquid
    val density = LocalDensity.current
    var dockClearance by remember(density) { mutableStateOf(96.dp) }
    // Состав панели редактируется в «Ещё». По умолчанию — четыре частых раздела;
    // панель всегда содержит не больше четырёх вкладок + «Ещё». Благодаря
    // weight(1f) в таб-барах меньшее число вкладок распределяется поровну.
    val navItems = navLayout.bottom.map { key ->
        Triple(key, if (key == "schedule" && !sideNav) Words.ScheduleShort.text else NavTabs.label(key), NavTabs.icon(key))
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
    val dispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val isDetail = backStack.isNotEmpty() && (backStack.last().tab == "search" ||
        currentTab == "search" || currentTab == "settings" || serviceTarget != null ||
        marksSubjectId != null || scheduleDate != null || currentTab == "homeworks" && backStack.last().tab == "dashboard")
    val up: (@Composable () -> Unit)? = if (isDetail) {
        { IconButton(onClick = { dispatcher?.onBackPressed() }) {
            Icon(painterResource(R.drawable.ic_back_diary), Words.NavigateBack.text)
        } }
    } else null
    val topActions: @Composable RowScope.() -> Unit = {
        if (isPreview) {
            IconButton(onClick = onLogout) {
                Icon(painterResource(R.drawable.ic_close_preview), "${Words.Exit.text} · ${Words.PreviewMode.text}")
            }
        }
        if (currentTab != "search") {
            IconButton(onClick = { navigateTo(NavState(tab = "search")) }) {
                Icon(painterResource(R.drawable.ic_nav_search), Words.OlympiadSearch.text)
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
        if (currentTab != "settings") IconButton(onClick = { navigateTo(NavState(tab = "settings")) }) {
            Icon(
                painter = painterResource(R.drawable.ic_settings),
                contentDescription = Words.SettingsAndProfile.text
            )
        }
    }
    BuildInformationHost { buildInfo ->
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
        containerColor = if (liquid || LocalAppearance.current.wallpaper != null || LocalAppearance.current.mode != WeatherMode.OFF) Color.Transparent else MaterialTheme.colorScheme.background,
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
                LiquidTopBar(screenTitle, topActions, up)
                return@Scaffold
            }
            TopAppBar(
                navigationIcon = { up?.invoke() },
                title = {
                    Text(
                        screenTitle,
                        style = if (currentTab == "dashboard") MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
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
            val diaryState = key(store, studentId, isPreview) { rememberSaveableStateHolder() }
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
                Box(Modifier.fillMaxSize().testTag("screen-$tab")) {
                when (tab) {
                    "dashboard", "search" -> diaryState.SaveableStateProvider(tab) {
                        DashboardScreen(client, store, studentId,
                        studentName = MeshCore.asString(activeChild?.opt("shortName")),
                        className = MeshCore.asString(activeChild?.opt("className")),
                        schoolName = MeshCore.asString(activeChild?.opt("schoolShort")),
                        open = { navigateTo(NavState(tab = it)) },
                        openSchedule = { navigateTo(NavState(tab = "schedule", scheduleDate = it)) },
                        openHomework = { navigateTo(NavState(tab = "homeworks", target = it)) },
                        openSubject = { id, name -> navigateTo(NavState(tab = "marks", marksSubjectId = id, marksSubjectName = name)) },
                        openService = { navigateTo(NavState(tab = "services", service = it)) }, search = tab == "search")
                    }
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
                        gradeLevel = activeChild?.optString("className")?.takeWhile(Char::isDigit)?.toIntOrNull(),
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
                        initialDate = scheduleDate,
                        onHomeworkClick = { navigateTo(NavState(tab = "homeworks", target = it)) }
                    )
                    "attendance" -> AttendanceScreen(client, studentId, personId)
                    "moskvenok" -> MoskvenokScreen(store)
                    "olympiads" -> OlympiadScreen(
                        client = client,
                        onAttemptOpenChanged = { olympiadAttemptOpen = it },
                    )
                    "services" -> SchoolServicesScreen(client, store, studentId, personId, activeChild, serviceTarget)
                    "portfolio" -> PortfolioScreen(client, personId)
                    "food" -> FoodScreen(store, client, personId)
                    "settings" -> SettingsScreen(store, client, profile, onLogout, buildInfo, activeStudentId = studentId)
                }
                }
            }
            if (plainDock) {
                MeshFloatingDock(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = bottomInset + 24.dp)
                        .onSizeChanged { dockClearance = with(density) { it.height.toDp() } + 32.dp },
                    items = navItems,
                    selected = bottomSelected,
                    onSelect = ::onBottomSelect
                )
            }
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
                modifier = Modifier.testTag("nav-${item.key}"),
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
    val selectedIndex = items.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    Surface(
        modifier = modifier.widthIn(max = 480.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = scheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        shadowElevation = 4.dp
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp)) {
            val width = maxWidth / items.size.coerceAtLeast(1)
            val offset by animateDpAsState(width * selectedIndex, motion.defaultSpatialSpec(), label = "dockIndicator")
            Box(Modifier.offset(x = offset).width(width).height(32.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 48.dp, height = 32.dp).clip(CircleShape).background(scheme.secondaryContainer))
            }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                items.forEach { (key, label, iconRes) ->
                    val isSelected = key == selected
                    val ink = if (isSelected) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                    Column(
                        Modifier.weight(1f).fillMaxHeight().testTag("nav-$key").clip(MaterialTheme.shapes.medium)
                            .semantics { this.selected = isSelected }
                            .clickable(role = androidx.compose.ui.semantics.Role.Tab) { onSelect(key) }
                            .heightIn(min = 52.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                            Icon(painterResource(iconRes), null, Modifier.size(22.dp), tint = ink)
                        }
                        Text(label, style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (key == selected) FontWeight.Bold else FontWeight.Medium,
                            color = scheme.onSurface, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreSheetContent(
    keys: List<String>,
    onEditTabs: () -> Unit,
    onOpen: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = Words.More.text,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 10.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        GlassTonalButton(
            onClick = onEditTabs,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("✎")
            Spacer(Modifier.width(6.dp))
            Text(Words.EditTabs.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        modifier = Modifier.weight(1f).testTag("nav-$key")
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
    store: SessionStore,
    onLogin: (String) -> Unit,
    loading: Boolean,
    error: String?,
    onPreview: () -> Unit = {},
    restoreSession: Boolean = true,
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.align(Alignment.End)) { LanguagePicker() }
        ShapedPainterIcon(
            iconRes = R.drawable.ic_diary_school,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            size = 88.dp,
        )
        Spacer(Modifier.height(18.dp))
        Text(
            Words.DiaryWelcome.text,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))

        Text(Words.DiaryWelcomeHint.text, style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(20.dp))

        // Основной и единственный видимый способ входа — одноразовая QR-ссылка.
        // Панель сама чинит устаревший токен по сохранённым кукам.
        QrLoginPanel(store = store, onLogin = onLogin, loading = loading, restoreSession = restoreSession)

        Spacer(Modifier.height(12.dp))
        GlassOutlinedButton(
            onClick = onPreview,
            enabled = !loading,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        ) {
            Text(Words.PreviewWithoutSignIn.text, style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }

        Spacer(Modifier.height(12.dp))
        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }

}
