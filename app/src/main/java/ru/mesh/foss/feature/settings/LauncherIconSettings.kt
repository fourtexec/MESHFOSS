package ru.mesh.foss.feature.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import ru.mesh.foss.R
import ru.mesh.foss.core.Words
import ru.mesh.foss.ui.ExpressiveSectionHeader
import ru.mesh.foss.ui.GlassFilterChip

private enum class LauncherIcon(val alias: String, val drawable: Int, val title: Words) {
    DEFAULT("ru.mesh.foss.app.LauncherDefault", R.mipmap.ic_launcher, Words.SystemTypeface),
    OCEAN("ru.mesh.foss.app.LauncherOcean", R.mipmap.ic_launcher_ocean, Words.Ocean),
    FOREST("ru.mesh.foss.app.LauncherForest", R.mipmap.ic_launcher_forest, Words.Forest);

    fun component(context: Context) = ComponentName(context.packageName, alias)
}

private fun currentIcon(context: Context): LauncherIcon = LauncherIcon.entries.firstOrNull {
    context.packageManager.getComponentEnabledSetting(it.component(context)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
} ?: LauncherIcon.DEFAULT

private fun changeIcon(context: Context, target: LauncherIcon) {
    val pm = context.packageManager
    // Older launchers update aliases individually. Keep one launcher entry enabled throughout.
    val ordered = listOf(target) + LauncherIcon.entries.filter { it != target }
    fun state(icon: LauncherIcon) = if (icon == target) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    if (Build.VERSION.SDK_INT >= 33) {
        pm.setComponentEnabledSettings(ordered.map {
            PackageManager.ComponentEnabledSetting(it.component(context), state(it), PackageManager.DONT_KILL_APP)
        })
    } else {
        ordered.forEach { pm.setComponentEnabledSetting(it.component(context), state(it), PackageManager.DONT_KILL_APP) }
    }
}

@Composable
internal fun LauncherIconSettings() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(currentIcon(context)) }
    var failed by remember { mutableStateOf(false) }
    ExpressiveSectionHeader(title = Words.LauncherIcon.text)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (icon in LauncherIcon.entries) {
            GlassFilterChip(selected == icon, {
                if (selected != icon) {
                    failed = runCatching { changeIcon(context, icon) }.isFailure
                    selected = currentIcon(context)
                }
            }, {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val image = remember(context, icon) {
                        context.getDrawable(icon.drawable)?.toBitmap(72, 72)?.asImageBitmap()
                    }
                    if (image != null) Image(image, null, Modifier.size(24.dp))
                    Text(icon.title.text)
                }
            })
        }
    }
    if (failed) Text(Words.IconChangeFailed.text, color = MaterialTheme.colorScheme.error)
}
