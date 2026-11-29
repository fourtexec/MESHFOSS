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
    var monthly by remember { mutableStateOf(false) }
    var board by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload, subjectId, monthly) {
        loading = true
        error = null
        try {
            if (subjects.isEmpty()) {
                subjects = withContext(Dispatchers.IO) { client.getSubjects(personId).objects() }
            }
            board = withContext(Dispatchers.IO) {
                client.getRankBoard(personId, MeshCore.today(), subjectId, monthly = monthly)
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить рейтинг"
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        SectionHeader("Рейтинг класса", if (monthly) "Месяц · ${MeshCore.dateShort(MeshCore.today())}" else "Год · ${MeshCore.dateShort(MeshCore.today())}")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Год", selected = !monthly) { monthly = false }
            Chip("Месяц", selected = monthly) { monthly = true }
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
                            // Рост/снижение среднего балла и позиции относительно прошлого периода.
                            summary.optJSONObject("myRow")?.let { me ->
                                DeltaRow("Средняя за период", me.num("averageDelta"))
                                me.intOrNull("placeDelta")?.let { delta ->
                                    val text = when {
                                        delta > 0 -> "↑ на $delta"
                                        delta < 0 -> "↓ на ${-delta}"
                                        else -> "без изменений"
                                    }
                                    LabeledValue("Позиция", text)
                                }
                            }
                        }
                    }
                    items(rows) { row ->
                        Panel {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${row.optText("rankLabel")}  ${row.optText("name")}",
                                    color = if (row.bool("isMe")) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                TrendArrow(row.intOrNull("trendDirection"))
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
private fun DeltaRow(label: String, delta: Double?) {
    if (delta == null) return
    val text = when {
        delta > 0 -> "↑ +${fmt(delta)}"
        delta < 0 -> "↓ ${fmt(delta)}"
        else -> "без изменений"
    }
    LabeledValue(label, text)
}

@Composable
private fun TrendArrow(direction: Int?) {
    val (symbol, color) = when (direction) {
        1 -> "↑" to MaterialTheme.colorScheme.tertiary
        -1 -> "↓" to MaterialTheme.colorScheme.error
        else -> "•" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(symbol, color = color, modifier = Modifier.padding(end = 8.dp))
}

@Composable
fun AttendanceScreen(client: MeshClient, studentId: String?, personId: String?) {
    // API visit_durations: период не длиннее 7 дней (иначе HTTP 400).
    var from by remember { mutableStateOf(MeshCore.addDays(MeshCore.today(), -6)) }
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
    var days by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var weekOffset by remember { mutableIntStateOf(0) }

    val from = MeshCore.addDays(MeshCore.today(), weekOffset * 7)
    val to = MeshCore.addDays(from, 6)

    LaunchedEffect(from, reload) {
        loading = true
        error = null
        try {
            val loaded = withContext(Dispatchers.IO) {
                // getFoodBalance/getFoodMenu уже нормализуют ответ: второй проход
                // normalizeFoodMenu по полю complexes давал пустые дни.
                val b = runCatching { client.getFoodBalance(personId).objects() }
                    .getOrDefault(emptyList())
                val m = runCatching { client.getFoodMenu(personId, from, to).objects() }
                    .getOrDefault(emptyList())
                b to m
            }
            balance = loaded.first
            days = loaded.second.filter {
                (it.optJSONArray("complexes")?.length() ?: 0) > 0
            }
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить питание"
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
            OutlinedButton(onClick = { weekOffset-- }) { Text("‹ неделя") }
            Text(
                "${MeshCore.dateShort(from)} — ${MeshCore.dateShort(to)}",
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedButton(onClick = { weekOffset++ }) { Text("неделя ›") }
            OutlinedButton(onClick = { weekOffset = 0 }) { Text("Эта неделя") }
        }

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
                if (days.isEmpty()) {
                    item { EmptyState("На этой неделе меню нет") }
                }
                days.forEach { day ->
                    item {
                        Text(
                            weekdayDate(day.str("date")),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    val complexes = day.optJSONArray("complexes")?.objects().orEmpty()
                    items(complexes) { complex ->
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
}

@Composable
fun MoskvenokScreen(store: LinuxSessionStore) {
    var payload by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var enabling by remember { mutableStateOf(false) }
    var needsEnable by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    // Срок действия QR: barcode_valid_time в миллисекундах (~5 минут).
    var expiresAt by remember { mutableStateOf(0L) }
    var remainingMs by remember { mutableStateOf(0L) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(expiresAt) {
        if (expiresAt <= 0L) {
            remainingMs = 0L
            return@LaunchedEffect
        }
        while (true) {
            val left = expiresAt - System.currentTimeMillis()
            if (left <= 0L) {
                remainingMs = 0L
                // QR устарел: сервер выдаёт новый, перезагружаем автоматически.
                expiresAt = 0L
                reload++
                break
            }
            remainingMs = left
            kotlinx.coroutines.delay(250)
        }
    }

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
                    val document = MoskvenokApi.document(sid, store.deviceId, docId, refresh = true)
                    val valid = document.optLong("barcode_valid_time", 0L)
                    expiresAt = if (valid > 0L) System.currentTimeMillis() + valid else 0L
                    remainingMs = valid
                    MoskvenokApi.barcodePayload(document) ?: throw IllegalStateException("Сервер ещё не отдал QR")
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
                if (remainingMs > 0L) {
                    val seconds = remainingMs / 1000
                    Text(
                        "Действует: %d:%02d".format(seconds / 60, seconds % 60),
                        color = if (seconds < 30) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text("QR устарел — обновляю…", color = MaterialTheme.colorScheme.error)
                }
                Text(payload!!, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { reload++ }) { Text("Обновить QR") }
            }
        }
    }
}

@Composable
internal fun QrImage(payload: String) {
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
