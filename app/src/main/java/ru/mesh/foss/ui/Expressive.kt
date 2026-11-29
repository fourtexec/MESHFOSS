@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.mesh.foss.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon

/*
 * Material 3 Expressive helpers for the M3E (`Design.PLAIN`) variant.
 *
 * NOT Liquid Glass. No blur / no refraction / no glass here. These build on
 * Material 3 Expressive itself: `MaterialShapes`, spring `MotionScheme`, and
 * expressive `Shapes`. Patterns adapted from cloned references
 * `owenewans/owenclave` (ExpressiveComponents.kt) and `ianshulyadav/PixelMusic`.
 */

/**
 * A deterministic palette of playful [MaterialShapes] polygons. Every screen can
 * give an entity (subject, contest, profile) a stable, recognizable shape.
 */
val ExpressiveShapePalette: List<RoundedPolygon> = listOf(
    MaterialShapes.Cookie7Sided,
    MaterialShapes.Cookie9Sided,
    MaterialShapes.Clover4Leaf,
    MaterialShapes.Sunny,
    MaterialShapes.Gem,
    MaterialShapes.Flower,
    MaterialShapes.Cookie12Sided,
    MaterialShapes.PuffyDiamond,
    MaterialShapes.Pentagon,
    MaterialShapes.SoftBurst,
    MaterialShapes.Cookie6Sided,
    MaterialShapes.VerySunny,
)

/** Stable polygon for a string seed (same seed → same shape across launches). */
fun shapeForSeed(seed: String): RoundedPolygon {
    val index = (seed.hashCode() % ExpressiveShapePalette.size + ExpressiveShapePalette.size) %
        ExpressiveShapePalette.size
    return ExpressiveShapePalette[index]
}

/**
 * M3E icon-in-shape container. Defaults to a `MaterialShapes` cookie; caller may
 * pass any polygon. The icon itself is never scaled (project rule); only the
 * container shape changes.
 */
@Composable
fun ShapedIcon(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    polygon: RoundedPolygon = MaterialShapes.Cookie7Sided,
) {
    if (LocalDesign.current == Design.LIQUID) {
        // Liquid glass must stay free of M3E shape decoration.
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = modifier.size(size * 0.6f),
        )
        return
    }
    // `toShape()` is @Composable in material3, so it must be called in the
    // composable body, not inside a `remember` calculation lambda.
    val shape = polygon.toShape()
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

/** Same M3E container, but for a `painterResource` drawable. */
@Composable
fun ShapedPainterIcon(
    iconRes: Int,
    containerColor: Color,
    contentColor: Color,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    polygon: RoundedPolygon = MaterialShapes.Cookie7Sided,
) {
    if (LocalDesign.current == Design.LIQUID) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = modifier.size(size * 0.6f),
        )
        return
    }
    val shape = polygon.toShape()
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

/**
 * Rank medal for leaderboards: gold / silver / bronze `MaterialShapes.Gem`
 * for the podium, neutral pill for everyone else. No icon scaling on press.
 */
@Composable
fun ExpressiveRankBadge(
    place: Int,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
) {
    if (LocalDesign.current == Design.LIQUID) {
        Box(modifier.size(size), contentAlignment = Alignment.Center) {
            Text(
                text = if (place > 0) place.toString() else "—",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    val shape: Shape = if (place in 1..3) MaterialShapes.Gem.toShape() else CircleShape
    val container = when (place) {
        1 -> Color(0xFFFFD54F)
        2 -> Color(0xFFCFD8DC)
        3 -> Color(0xFFD7A86E)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = if (place in 1..3) Color(0xFF241C12) else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (place > 0) place.toString() else "—",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = content,
        )
    }
}

/**
 * Expressive section header: a short primary bar + title (+ optional subtitle).
 * A visual anchor between groups of cards, in M3E language.
 */
@Composable
fun ExpressiveSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    if (LocalDesign.current == Design.LIQUID) {
        Text(
            text = title,
            modifier = modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 10.dp, bottom = 4.dp),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 4.dp, height = 18.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Full-screen M3E loader with shape-morphing contained indicator. */
@Composable
fun ExpressiveLoading(modifier: Modifier = Modifier) {
    if (LocalDesign.current == Design.LIQUID) {
        LoadingIndicator(modifier = modifier)
        return
    }
    ContainedLoadingIndicator(modifier = modifier)
}

/**
 * M3E panel background for surfaces that previously relied only on Liquid
 * `glassPane()`. In PLAIN it paints a solid tonal container; in LIQUID it is a
 * no-op so the real glass stays untouched.
 */
@Composable
fun Modifier.m3ePanel(
    shape: Shape = MaterialTheme.shapes.extraLarge,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
): Modifier = if (LocalDesign.current == Design.LIQUID) {
    this
} else {
    this.clip(shape).background(color)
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
