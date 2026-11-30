package ru.mesh.foss

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.mesh.foss.feature.settings.AboutApp
import ru.mesh.foss.feature.settings.BuildInformationHost
import ru.mesh.foss.feature.settings.VersionRowTapCount

@RunWith(AndroidJUnit4::class)
class BuildInformationTest {
    @get:Rule val ui = createComposeRule()

    @Test fun versionRowAcceptsTouchesAtItsCentre() {
        ui.setContent { MaterialTheme { BuildInformationHost { open -> AboutApp(open) } } }
        val tag = hasTestTag("build-version")
        ui.onNode(tag and SemanticsMatcher.expectValue(VersionRowTapCount, 0), useUnmergedTree = true).assertExists()
        repeat(7) { index ->
            ui.onNodeWithTag("build-version").performTouchInput { click() }
            if (index < 6) {
                ui.onNode(tag and SemanticsMatcher.expectValue(VersionRowTapCount, index + 1),
                    useUnmergedTree = true).assertExists()
            }
        }
        ui.onNodeWithTag("build-artwork", useUnmergedTree = true).assertExists()
    }
}
