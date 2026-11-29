@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.mesh.foss.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Material 3 Expressive helpers for the M3E (`Design.PLAIN`) variant.
 *
 * NOT Liquid Glass. No blur / no refraction / no glass here. These build on
 * Material 3 Expressive itself: `MaterialShapes`, spring `MotionScheme`, and
 * expressive `Shapes`. Patterns adapted from cloned references
 * `owenewans/owenclave` (ExpressiveComponents.kt) and `ianshulyadav/PixelMusic`.
 */

/**
 * M3E icon-in-shape container. [polygonShape] defaults to a `MaterialShapes`
 * cookie; caller may pass any Compose [Shape]. Icon itself is never scaled
 * (project rule); only the container shape changes.
 */
@Composable
fun ShapedIcon(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    polygonShape: Shape? = null,
) {
    val shape = polygonShape ?: MaterialShapes.Cookie7Sided.toShape()
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

/**
 * Per-position corner shape so a vertical stack reads as ONE rounded container
 * (big outer corners, tight inner corners). Use with a small gap. M3E, no glass.
 */
fun groupedItemShape(index: Int, count: Int, outer: Dp = 22.dp, inner: Dp = 5.dp): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(outer)
    index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
    index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
    else -> RoundedCornerShape(inner)
}

/** Transparent grouped column for expressive M3E stacks. */
@Composable
fun ExpressiveGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier.fillMaxWidth(), content = content)
}
