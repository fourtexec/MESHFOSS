package ru.mesh.foss.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val segmentGap = 2.dp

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
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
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
                    modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                        .then(itemModifier(option)).clip(shape).then(surface)
                        .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(option) })
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label(option), color = foreground, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
