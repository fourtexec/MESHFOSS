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
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.SemanticsProperties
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

    @Test fun prolongedTouchPlaysOneRoundAndBackReturnsToTheArtwork() {
        repeat(7) { ui.onNodeWithTag("build-version").performClick() }
        val art = hasTestTag("build-artwork")
        ui.onNode(hasContentDescription("MESHFOSS") and hasAnyAncestor(art))
            .performTouchInput { longClick(center) }
        val pattern = ui.onNodeWithTag("constellation-pattern").fetchSemanticsNode()
            .config[SemanticsProperties.Text].single().text.trim().split(Regex("\\s+"))
        org.junit.Assert.assertEquals(3, pattern.size)
        ui.onNodeWithTag("constellation-action").performScrollTo().performClick()
        pattern.forEach { ui.onNodeWithTag("constellation-pad-$it").performScrollTo().performClick() }
        val next = ui.onNodeWithTag("constellation-pattern").fetchSemanticsNode()
            .config[SemanticsProperties.Text].single().text.trim().split(Regex("\\s+"))
        org.junit.Assert.assertEquals(4, next.size)
        org.junit.Assert.assertEquals(pattern, next.take(3))
        ui.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        ui.onNodeWithTag("build-artwork").assertExists()
        ui.onNodeWithTag("constellation").assertDoesNotExist()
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
