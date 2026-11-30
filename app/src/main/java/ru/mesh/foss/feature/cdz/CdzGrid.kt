@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ru.mesh.foss.feature.cdz

import ru.mesh.foss.core.Words

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val CdzGridCellWidth = 132.dp
private val CdzGridCellHeight = 64.dp

@Composable
internal fun CdzGridResult(
    grid: CdzGrid?,
    values: Map<Pair<Int, Int>, CdzGridValue>,
    modifier: Modifier = Modifier,
) {
    if (grid == null) {
        Text(
            text = Words.CdzAnswerUnavailable.text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
        return
    }
    CdzGridContent(
        grid = grid,
        values = values,
        modifier = modifier,
    )
}

@Composable
private fun CdzGridContent(
    grid: CdzGrid,
    values: Map<Pair<Int, Int>, CdzGridValue>,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columnCount = grid.columns.size.coerceAtLeast(1)
        val cellWidth = maxOf(CdzGridCellWidth, maxWidth / columnCount.toFloat())
        val tableWidth = cellWidth * columnCount.toFloat()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll),
        ) {
            Column(
                modifier = Modifier
                    .width(tableWidth)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                grid.rows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        grid.columns.forEach { column ->
                            val cell = grid.cell(row, column)
                            CdzGridCellView(
                                cell = cell,
                                value = values[row to column],
                                width = cellWidth,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CdzGridCellView(
    cell: CdzGridCell?,
    value: CdzGridValue?,
    width: Dp,
) {
    val header = cell?.header == true
    val background = when {
        header -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surface
    }
    Surface(
        color = background,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(width)
            .height(CdzGridCellHeight),
    ) {
        CdzGridReadOnlyCell(cell = cell, value = value)
    }
}

@Composable
private fun CdzGridReadOnlyCell(
    cell: CdzGridCell?,
    value: CdzGridValue?,
) {
    if (cell == null) return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (cell.imageUrl.isNotBlank()) {
            CdzRemoteImage(
                url = cell.imageUrl,
                description = cell.imageDescription,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
            )
        }

        if (cell.header) {
            if (cell.text.isNotBlank()) {
                CdzRichText(
                    text = cell.text,
                    spans = cell.textSpans,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else if (value != null) {
            val selected = cell.options.filter { it.id in value.optionIds }
            if (selected.isNotEmpty()) {
                selected.forEach { option ->
                    val label = option.label()
                    if (label.isNotBlank()) {
                        CdzRichText(
                            text = label,
                            spans = option.textSpans,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else if (value.manual.isNotBlank()) {
                Text(
                    text = value.manual,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (value.optionIds.isNotEmpty()) {
                Text(
                    text = Words.CdzAnswerUnavailable.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
