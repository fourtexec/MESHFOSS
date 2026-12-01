package ru.mesh.foss.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

private val segmentGap = 2.dp
private val horizontalInset = 10.dp
private val verticalInset = 8.dp

private fun segmentShape(index: Int, lastIndex: Int): RoundedCornerShape {
    val outside = CornerSize(50)
    val inside = CornerSize(8.dp)
    val start = if (index == 0) outside else inside
    val end = if (index == lastIndex) outside else inside
    return RoundedCornerShape(start, end, end, start)
}

/** A row of equal choices that grows to the height of its longest label. */
@Composable
fun <T> ConnectedSelector(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    itemModifier: (T) -> Modifier = { Modifier },
) {
    if (options.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val liquid = LocalDesign.current == Design.LIQUID
    val labels = options.map(label)
    val labelStyle = MaterialTheme.typography.labelLarge.copy(textAlign = TextAlign.Center)
    val textMeasurer = rememberTextMeasurer()
    Box(modifier.fillMaxWidth()) {
        if (liquid) {
            BoxWithConstraints(Modifier.matchParentSize()) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(segmentGap)) {
                    options.forEachIndexed { index, _ ->
                        Box(
                            Modifier.weight(1f).fillMaxHeight()
                                .liquidGlass(shape = segmentShape(index, options.lastIndex), elevation = 3.dp)
                        )
                    }
                }
                val selectedIndex = options.indexOf(selected)
                if (selectedIndex >= 0) {
                    val slotWidth = (maxWidth - segmentGap * options.lastIndex) / options.size
                    val offset by animateDpAsState(
                        targetValue = (slotWidth + segmentGap) * selectedIndex,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f),
                        label = "segmentLensOffset"
                    )
                    Box(
                        Modifier.offset(x = offset).width(slotWidth).fillMaxHeight()
                            .liquidGlass(
                                shape = segmentShape(selectedIndex, options.lastIndex),
                                tint = scheme.primary.copy(alpha = 0.26f),
                                elevation = 3.dp
                            )
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup().layout { measurable, constraints ->
                // Weighted slots can differ by one pixel. Measure at the narrowest actual width
                // so a wrapped line in either slot always contributes its full height.
                val labelConstraints = if (constraints.hasBoundedWidth) {
                    val gaps = segmentGap.roundToPx() * options.lastIndex
                    val slotWidth = (constraints.maxWidth - gaps) / options.size
                    Constraints.fixedWidth((slotWidth - 2 * horizontalInset.roundToPx()).coerceAtLeast(0))
                } else {
                    Constraints()
                }
                val textHeight = labels.maxOf { text ->
                    textMeasurer.measure(text, style = labelStyle, constraints = labelConstraints).size.height
                }
                val height = maxOf(48.dp.roundToPx(), textHeight + 2 * verticalInset.roundToPx())
                    .coerceIn(constraints.minHeight, constraints.maxHeight)
                val row = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                layout(row.width, row.height) { row.placeRelative(0, 0) }
            },
            horizontalArrangement = Arrangement.spacedBy(segmentGap),
        ) {
            options.forEachIndexed { index, option ->
                val active = option == selected
                val shape = segmentShape(index, options.lastIndex)
                val foreground by animateColorAsState(
                    if (active && liquid) scheme.primary else if (active) scheme.onPrimary else scheme.onSurface,
                    label = "segmentLabelColor"
                )
                val surface = if (liquid) Modifier else {
                    val background by animateColorAsState(
                        if (active) scheme.primary else scheme.surfaceContainerHigh,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 700f),
                        label = "segmentFillColor"
                    )
                    Modifier.background(background)
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight()
                        .then(itemModifier(option)).clip(shape).then(surface)
                        .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(option) })
                        .padding(horizontal = horizontalInset, vertical = verticalInset),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labels[index],
                        modifier = Modifier.fillMaxWidth(),
                        color = foreground,
                        style = labelStyle,
                    )
                }
            }
        }
    }
}
