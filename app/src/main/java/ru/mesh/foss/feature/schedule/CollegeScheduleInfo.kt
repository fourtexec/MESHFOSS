package ru.mesh.foss.feature.schedule

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.mesh.foss.R
import ru.mesh.foss.core.CollegeDay
import ru.mesh.foss.ui.GlassCard
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun CollegeDayLabel(label: String, monday: Boolean, info: CollegeDay?) {
    val late = info?.arrival?.takeIf { it > 1 }
    val short = info?.shortDay == true
    val summary = info?.takeIf { it.pairs > 0 }?.let { collegeDayDescription(it) }
    Row(Modifier.then(if (summary != null) Modifier.semantics { contentDescription = "$label. $summary" } else Modifier),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        if (late != null) CollegeGlyph(late)
        Text(label, fontWeight = if (monday) FontWeight.Bold else FontWeight.Medium,
            color = if (monday) MaterialTheme.colorScheme.tertiary else androidx.compose.material3.LocalContentColor.current)
        if (short) CollegeGlyph(2)
    }
}

@Composable
private fun CollegeGlyph(kind: Int) {
    val ink = androidx.compose.material3.LocalContentColor.current
    Canvas(Modifier.size(8.dp)) {
        val points = when (kind) { 2 -> 10; 3 -> 4; else -> 3 }
        val outline = Path()
        repeat(points) { i ->
            val angle = 2 * PI * i / points - PI / 2
            val radius = size.minDimension * (if (points == 10 && i % 2 == 1) 0.24f else 0.5f)
            val point = center + Offset((cos(angle) * radius).toFloat(), (sin(angle) * radius).toFloat())
            if (i == 0) outline.moveTo(point.x, point.y) else outline.lineTo(point.x, point.y)
        }
        outline.close()
        drawPath(outline, ink)
    }
}

@Composable
internal fun collegeDayDescription(info: CollegeDay): String {
    val count = stringResource(R.string.schedule_pairs, info.pairs)
    val arrival = when (info.arrival) {
        2 -> R.string.schedule_second_pair
        3 -> R.string.schedule_third_pair
        4 -> R.string.schedule_fourth_pair
        else -> null
    }
    return if (arrival != null) "$count · ${stringResource(arrival)}" else count
}

@Composable
internal fun CollegeLocation(building: String) {
    GlassCard(Modifier.fillMaxWidth(), tint = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.schedule_location), style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
            Text(building, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
