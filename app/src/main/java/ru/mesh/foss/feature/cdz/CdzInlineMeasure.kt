package ru.mesh.foss.feature.cdz

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

internal fun inlinePlaceholderWidth(
    label: String,
    style: TextStyle,
    measurer: TextMeasurer,
    density: Density,
): TextUnit {
    val minWidth = with(density) { 36.dp.toPx() }
    val chromeWidth = with(density) { 30.dp.toPx() }
    val textWidth = if (label.isBlank()) {
        0f
    } else {
        measurer.measure(
            text = AnnotatedString(label),
            style = style,
            maxLines = 1,
            softWrap = false,
        ).size.width.toFloat()
    }
    return with(density) {
        (textWidth + chromeWidth).coerceAtLeast(minWidth).toSp()
    }
}
