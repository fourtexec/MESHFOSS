@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.mesh.foss.feature.cdz

import ru.mesh.foss.core.Words

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val CdzTableCellWidth = 132.dp
private val CdzTableCellHeight = 64.dp

/** Таблица в просмотре результата: без полей ввода и с ответом ученика. */
@Composable
internal fun CdzTableResult(
    table: CdzTable?,
    values: Map<Pair<Int, Int>, String>,
    modifier: Modifier = Modifier,
) {
    if (table == null) {
        Text(
            text = Words.CdzAnswerUnavailable.text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
        return
    }
    CdzTableContent(
        table = table,
        values = values,
        modifier = modifier,
    )
}

@Composable
private fun CdzTableContent(
    table: CdzTable,
    values: Map<Pair<Int, Int>, String>,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // На широком экране растягиваем немногочисленные колонки, а на узком
        // оставляем минимальную ширину и прокручиваем таблицу по горизонтали.
        val cellWidth = maxOf(CdzTableCellWidth, maxWidth / table.columns.toFloat())
        val tableWidth = cellWidth * table.columns.toFloat()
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
                for (row in 0 until table.rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (column in 0 until table.columns) {
                            val header = row < table.headerRows || column < table.headerColumns
                            val text = table.value(row, column)
                            CdzTableCell(
                                text = values[row to column] ?: text,
                                header = header,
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
private fun CdzTableCell(
    text: String,
    header: Boolean,
    width: Dp,
) {
    val background = when {
        header -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surface
    }
    Surface(
        color = background,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(width)
            .height(CdzTableCellHeight),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = text.ifBlank { if (header) "" else "—" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
