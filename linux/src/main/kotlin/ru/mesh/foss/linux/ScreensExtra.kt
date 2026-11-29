@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package ru.mesh.foss.linux

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.core.Words
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.MoskvenokApi
import ru.mesh.foss.data.model.AttendanceResponse
import ru.mesh.foss.data.model.VisitDurationsResponse

@Composable
fun RankingScreen(client: MeshClient, personId: String?) {
    var subjects by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var subjectId by remember { mutableStateOf<String?>(null) }
    var board by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            subjects = withContext(Dispatchers.IO) { client.getSubjects(personId).objects() }
            board = withContext(Dispatchers.IO) { client.getRankBoard(personId, MeshCore.today(), subjectId) }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить рейтинг"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(subjectId) {
        loading = true
        error = null
        try {
            board = withContext(Dispatchers.IO) { client.getRankBoard(personId, MeshCore.today(), subjectId) }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить рейтинг"
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        SectionHeader("Рейтинг класса", "Год · ${MeshCore.dateShort(MeshCore.today())}")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Все предметы", selected = subjectId == null) { subjectId = null }
            subjects.forEach { subject ->
                Chip(subject.str("name"), selected = subjectId == subject.str("id")) {
                    subjectId = subject.str("id")
                }
            }
        }
        Column(Modifier.height(12.dp)) {}
        when {
            loading -> LoadingBox("Считаю рейтинг…")
            error != null -> ErrorBox(error!!) { reload++ }
            board == null -> EmptyState("Нет данных")
            else -> {
                val summary = board!!.optJSONObject("summary") ?: JSONObject()
                val rows = board!!.optJSONArray("rows")?.objects().orEmpty()
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Panel("Моё место") {
                            LabeledValue("Средняя", summary.numberText("myAverage"))
                            LabeledValue("Место", summary.numberText("myPlace"))
                            LabeledValue("Средняя класса", summary.numberText("classAverage"))
                            LabeledValue("Впереди", summary.numberText("aheadOfMe"))
                        }
                    }
                    items(rows) { row ->
                        Panel {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${row.optText("rankLabel")}  ${row.optText("name")}",
                                    color = if (row.bool("isMe")) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                Text(row.numberText("average"))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AttendanceScreen(client: MeshClient, studentId: String?, personId: String?) {
    var from by remember { mutableStateOf(MeshCore.addDays(MeshCore.today(), -7)) }
    var to by remember { mutableStateOf(MeshCore.today()) }
    var attendance by remember { mutableStateOf<AttendanceResponse?>(null) }
    var visits by remember { mutableStateOf<VisitDurationsResponse?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(from, to, reload) {
        loading = true
        error = null
        try {
            val loaded = withContext(Dispatchers.IO) {
                val a = runCatching { client.getAttendance(studentId, from, to) }.getOrNull()
                val v = runCatching { client.getVisitDurations(personId, from, to) }.getOrNull()
                a to v
            }
            attendance = loaded.first
            visits = loaded.second
            if (loaded.first == null && loaded.second == null) {
                error = "Не удалось загрузить посещаемость"
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить посещаемость"
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = {
                from = MeshCore.addDays(from, -7)
                to = MeshCore.addDays(to, -7)
            }) { Text("‹ неделя") }
            Text("${MeshCore.dateShort(from)} — ${MeshCore.dateShort(to)}", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = {
                from = MeshCore.addDays(from, 7)
                to = MeshCore.addDays(to, 7)
            }) { Text("неделя ›") }
            OutlinedButton(onClick = {
                from = MeshCore.addDays(MeshCore.today(), -7)
                to = MeshCore.today()
            }) { Text("Сегодня") }
        }

        when {
            loading -> LoadingBox("Загружаю посещаемость…")
            error != null -> ErrorBox(error!!) { reload++ }
            else -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val days = attendance?.attendance.orEmpty()
                if (days.isEmpty()) {
                    item { EmptyState("Пропусков нет") }
                } else {
                    items(days) { day ->
                        Panel(humanDate(day.date)) {
                            if (!day.summary.isNullOrBlank()) Text(day.summary!!)
                            day.lessons.forEach { lesson ->
                                Text(
                                    "• ${lesson.subjectName.ifBlankDash()} — ${lesson.description.ifBlankDash()}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                val visitDays = visits?.payload.orEmpty()
                if (visitDays.isNotEmpty()) {
                    item { SectionHeader("Проходы") }
                    items(visitDays) { day ->
                        Panel(humanDate(day.date)) {
                            if (day.visits.isEmpty()) {
                                Text("Нет проходов", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            day.visits.forEach { entry ->
                                Text("Вход: ${entry.enteredAt.ifBlankDash()} · Выход: ${entry.leftAt.ifBlankDash()}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FoodScreen(client: MeshClient, personId: String?) {
    var balance by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var menu by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val today = MeshCore.today()
            val loaded = withContext(Dispatchers.IO) {
                val b = runCatching {
                    MeshCore.normalizeFoodBalance(client.getFoodBalance(personId)).objects()
                }.getOrDefault(emptyList())
                val m = runCatching {
                    MeshCore.normalizeFoodMenu(client.getFoodMenu(personId, today, today)).objects()
                }.getOrDefault(emptyList())
                b to m
            }
            balance = loaded.first
            menu = loaded.second
            if (balance.isEmpty() && menu.isEmpty()) error = "Нет данных о питании"
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить питание"
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        SectionHeader("Питание", humanDate(MeshCore.today()))
        when {
            loading -> LoadingBox("Загружаю меню…")
            error != null -> ErrorBox(error!!) { reload++ }
            else -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (balance.isNotEmpty()) {
                    item {
                        Panel("Баланс") {
                            balance.forEach { item ->
                                LabeledValue(
                                    item.str("organizationName").ifBlank { "Счёт" },
                                    MeshCore.formatMoney(item.optLong("balance", 0L)),
                                )
                            }
                        }
                    }
                }
                items(menu) { complex ->
                    Panel(complex.optText("name")) {
                        Text(
                            listOf(complex.str("kindLabel"), complex.str("priceLabel"))
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        MeshCore.foodDishesByCalories(complex.optJSONArray("dishes") ?: org.json.JSONArray())
                            .objects()
                            .forEach { dish ->
                                Text("• ${dish.optText("name")} ${dish.str("weight")}".trim())
                            }
                    }
                }
            }
        }
    }
}

@Composable
fun MoskvenokScreen(store: LinuxSessionStore) {
    var payload by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var enabling by remember { mutableStateOf(false) }
    var needsEnable by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reload) {
        loading = true
        error = null
        needsEnable = false
        try {
            val result = withContext(Dispatchers.IO) {
                val sid = MoskvenokApi.obtainSession(store.cookieJar(), store.deviceId)
                    ?: throw IllegalStateException("Нет сессии Москвёнка")
                val objects = MoskvenokApi.objects(sid, store.deviceId, forceRefresh = true)
                if (!MoskvenokApi.isEnabled(objects)) {
                    null
                } else {
                    val docId = MoskvenokApi.meshDocId(objects, store.personId)
                        ?: throw IllegalStateException("В профиле нет документа Москвёнка")
                    MoskvenokApi.barcodePayload(
                        MoskvenokApi.document(sid, store.deviceId, docId, refresh = true)
                    ) ?: throw IllegalStateException("Сервер ещё не отдал QR")
                }
            }
            if (result == null) needsEnable = true else payload = result
        } catch (e: Exception) {
            error = e.message ?: "Не удалось получить QR"
        } finally {
            loading = false
        }
    }

    fun enableCard() {
        enabling = true
        error = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val sid = MoskvenokApi.obtainSession(store.cookieJar(), store.deviceId)
                        ?: throw IllegalStateException("Нет сессии Москвёнка")
                    MoskvenokApi.enable(sid, store.deviceId)
                }
                reload++
            } catch (e: Exception) {
                error = e.message ?: "Не удалось включить карту"
            } finally {
                enabling = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SectionHeader("Москвёнок", "QR для прохода")
        when {
            loading -> LoadingBox("Готовлю QR…")
            needsEnable -> Panel("Карта не включена") {
                Text(
                    "На этом устройстве карта Москвёнка ещё не включена. " +
                        "Включение — та же операция, что и в официальном приложении.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = ::enableCard, enabled = !enabling) {
                    Text(if (enabling) "Включаю…" else "Включить карту")
                }
            }

            error != null -> ErrorBox(error!!) { reload++ }
            payload != null -> {
                QrImage(payload!!)
                Text(payload!!, style = MaterialTheme.typography.bodySmall)
                Button(onClick = { reload++ }) { Text("Обновить QR") }
            }
        }
    }
}

@Composable
private fun QrImage(payload: String) {
    val bitmap = remember(payload) {
        runCatching {
            val matrix = MultiFormatWriter().encode(payload, BarcodeFormat.QR_CODE, 512, 512)
            val surface = Surface.makeRasterN32Premul(512, 512)
            val canvas = surface.canvas
            canvas.clear(0xFFFFFFFF.toInt())
            val paint = Paint().apply { color = 0xFF000000.toInt() }
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    if (matrix.get(x, y)) {
                        canvas.drawRect(Rect.makeXYWH(x.toFloat(), y.toFloat(), 1f, 1f), paint)
                    }
                }
            }
            surface.makeImageSnapshot().toComposeImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "QR Москвёнок",
            modifier = Modifier.size(280.dp),
        )
    }
}

@Composable
fun ProfileScreen(profile: JSONObject, store: LinuxSessionStore) {
    val parent = profile.optJSONObject("parent") ?: JSONObject()
    val children = profile.optJSONArray("children")?.objects().orEmpty()

    Column(Modifier.fillMaxSize()) {
        SectionHeader("Профиль")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Panel("Родитель") {
                    LabeledValue("Имя", parent.optText("name"))
                    LabeledValue("Email", parent.optText("email"))
                    LabeledValue("Телефон", parent.optText("phone"))
                }
            }
            items(children) { child ->
                Panel(child.optText("name")) {
                    LabeledValue("Класс", child.optText("className"))
                    LabeledValue("Школа", child.optText("schoolName"))
                    LabeledValue("studentId", store.studentId ?: "—")
                    LabeledValue("personId", store.personId ?: "—")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    store: LinuxSessionStore,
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
    var currentDesign by remember { mutableStateOf(design) }
    var currentAccent by remember { mutableStateOf(accent) }

    Column(Modifier.fillMaxSize()) {
        SectionHeader("Настройки")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Panel("Аккаунты") {
                    registry.accounts().forEach { account ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Chip(
                                account.title.ifBlank { account.scope.ifBlank { "Основной" } },
                                selected = account.scope == store.scope,
                            ) { onSwitchAccount(account.scope) }
                            if (registry.accounts().size > 1) {
                                TextButton(onClick = { onRemoveAccount(account.scope) }) {
                                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onAddAccount) { Text("Добавить аккаунт") }
                    }
                }
            }
            item {
                Panel("Оформление") {
                    Text("Стиль", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinuxDesign.all.forEach { (id, name) ->
                            Chip(name, selected = currentDesign == id) {
                                LinuxSettings.setDesign(id)
                                currentDesign = id
                                onDesignChange(id)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Цвет", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinuxAccents.all.forEach { item ->
                            AccentChip(item, selected = currentAccent == item.id) {
                                LinuxSettings.setAccent(item.id)
                                currentAccent = item.id
                                onAccentChange(item.id)
                            }
                        }
                    }
                }
            }
            item {
                Panel("Сессия") {
                    LabeledValue("Ученик", store.studentName ?: "—")
                    LabeledValue("Токен", if (store.token.isNullOrBlank()) "нет" else "есть")
                    LabeledValue("Cookie", if (store.authCookies.isBlank()) "нет" else "есть")
                    if (preview) LabeledValue("Режим", "предпросмотр")
                }
            }
            item { UpdatePanel() }
            item {
                Panel("Файлы") {
                    LabeledValue("Папка приложения", LinuxPaths.home.toString())
                    LabeledValue("Сессия", LinuxPaths.sessionFile(store.scope).fileName.toString())
                    LabeledValue("Настройки", LinuxPaths.settingsFile.fileName.toString())
                    LabeledValue("Журнал", LinuxPaths.logFile.fileName.toString())
                }
            }
            item {
                Button(onClick = onLogout) { Text(Words.SignOut.text) }
            }
        }
    }
}
