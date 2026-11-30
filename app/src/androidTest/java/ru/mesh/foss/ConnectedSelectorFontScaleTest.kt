package ru.mesh.foss

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.mesh.foss.ui.ConnectedSelector

@RunWith(AndroidJUnit4::class)
class ConnectedSelectorFontScaleTest {
    @get:Rule val ui = createComposeRule()

    @Test fun connectedControlsKeepMultilineLabelsCentredAtDoubleFontScale() {
        val labels = listOf("Оценки по предмету", "Оценки к исправлению")
        val row = labels.mapIndexed { index, label -> "large-option-$index" to label }
        ui.setContent {
            val scaled = Density(LocalDensity.current.density, fontScale = 2f)
            CompositionLocalProvider(LocalDensity provides scaled) {
                MaterialTheme {
                    Box(Modifier.width(328.dp).testTag("screen-large-text")) {
                        var selected by remember { mutableIntStateOf(0) }
                        ConnectedSelector(
                            options = labels.indices.toList(), selected = selected, onSelect = { selected = it },
                            label = { labels[it] }, itemModifier = { Modifier.testTag(row[it].first) }
                        )
                    }
                }
            }
        }
        ui.onNodeWithTag(row.last().first).performTouchInput { click() }
        ui.onNodeWithTag(row.last().first).assertIsSelected()
        ui.assertConnectedControls("large-text", listOf(row), expectMultiline = true)
    }
}
