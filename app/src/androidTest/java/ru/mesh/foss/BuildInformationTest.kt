package ru.mesh.foss

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.mesh.foss.feature.settings.AboutApp
import ru.mesh.foss.feature.settings.BuildInformationHost
import ru.mesh.foss.feature.settings.VersionRowTapCount

@RunWith(AndroidJUnit4::class)
class BuildInformationTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    @Before fun displayBuildInformation() {
        ui.setContent { MaterialTheme { BuildInformationHost { gate -> AboutApp(gate) } } }
    }

    private fun assertTapCount(count: Int) {
        val row = hasTestTag("build-version") and SemanticsMatcher.expectValue(VersionRowTapCount, count)
        ui.onNode(row, useUnmergedTree = true).assertExists()
    }

    @Test fun versionRowAcceptsTouchAtItsCentre() {
        assertTapCount(0)
        ui.onNodeWithTag("build-version").performTouchInput { click() }
        assertTapCount(1)
    }

    @Test fun accessibilityActivationOpensBuildInformationAndBackRestoresTheRow() {
        repeat(7) { index ->
            assertTapCount(index)
            ui.onNodeWithTag("build-version").performSemanticsAction(SemanticsActions.OnClick)
        }
        val panel = ui.onNodeWithTag("build-artwork", useUnmergedTree = true)
        panel.assertExists()
        ui.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        panel.assertDoesNotExist()
        assertTapCount(0)
    }
}
