package ru.mesh.foss.linux

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Surface
import ru.mesh.foss.core.Lang

fun main() {
    installLinuxLogging()
    LinuxAnalytics.init()
    LinuxAnalytics.reportLaunch()
    // Linux-клиент намеренно только на русском.
    Lang.select("ru")

    application {
        val windowState = rememberWindowState(width = 1280.dp, height = 860.dp)
        var design by remember { mutableStateOf(LinuxSettings.design()) }
        var accent by remember { mutableStateOf(LinuxSettings.accent()) }
        var appWindow by remember { mutableStateOf<java.awt.Window?>(null) }
        val icon = remember { appIcon() }

        Window(
            onCloseRequest = ::exitApplication,
            title = "MESHFOSS",
            state = windowState,
            icon = icon,
        ) {
            appWindow = window
            MeshLinuxTheme(design, accent) {
                LinuxApp(
                    design = design,
                    accent = accent,
                    onDesignChange = { next ->
                        LinuxSettings.setDesign(next)
                        design = next
                    },
                    onAccentChange = { next ->
                        LinuxSettings.setAccent(next)
                        accent = next
                    },
                )
            }
        }

        // Трей есть не в каждом окружении (Wayland/GNOME без расширений):
        // без поддержки просто работаем обычным окном.
        if (java.awt.SystemTray.isSupported()) {
            Tray(
                icon = icon,
                tooltip = "MESHFOSS",
                onAction = {
                    windowState.isMinimized = false
                    appWindow?.toFront()
                },
                menu = {
                    Item("Открыть MESHFOSS") {
                        windowState.isMinimized = false
                        appWindow?.toFront()
                    }
                    Item("Свернуть") { windowState.isMinimized = true }
                    Separator()
                    Item("Выход") { exitApplication() }
                },
            )
        }
    }
}

/** Иконка приложения — та же, что в Android: бирюзовый градиент и белые столбцы. */
private fun appIcon(): BitmapPainter = runCatching {
    val stream = Thread.currentThread().contextClassLoader?.getResourceAsStream("icon.png")
        ?: object {}.javaClass.getResourceAsStream("/icon.png")
    requireNotNull(stream)
    stream.use {
        BitmapPainter(org.jetbrains.skia.Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap())
    }
}.getOrElse { BitmapPainter(fallbackIcon().toComposeImageBitmap()) }

/** Запасная иконка, если PNG не попал в classpath. */
private fun fallbackIcon() = Surface.makeRasterN32Premul(64, 64).let { surface ->
    val canvas = surface.canvas
    canvas.clear(0x00000000)
    canvas.drawRect(org.jetbrains.skia.Rect.makeWH(64f, 64f), Paint().apply {
        color = 0xFF397C8F.toInt()
        isAntiAlias = true
    })
    val bars = listOf(14f to 36f, 29f to 26f, 44f to 16f)
    bars.forEach { (x, y) ->
        canvas.drawRect(org.jetbrains.skia.Rect.makeXYWH(x, y, 8f, 44f - y + 16f), Paint().apply {
            color = 0xFFFFFFFF.toInt()
            isAntiAlias = true
        })
    }
    surface.makeImageSnapshot()
}
