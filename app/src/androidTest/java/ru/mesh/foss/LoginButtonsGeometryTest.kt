package ru.mesh.foss

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.mesh.foss.app.LoginScreen
import ru.mesh.foss.core.Words
import ru.mesh.foss.data.SessionStore
import ru.mesh.foss.ui.Design
import ru.mesh.foss.ui.LocalDesign

@RunWith(AndroidJUnit4::class)
class LoginButtonsGeometryTest {
    @get:Rule val ui = createComposeRule()

    @Test fun qrActionCentresIconAndWrappedLabelAtDoubleFontScaleInPlain() = checkLayout(Design.PLAIN)

    @Test fun qrActionCentresIconAndWrappedLabelAtDoubleFontScaleInLiquid() = checkLayout(Design.LIQUID)

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    private fun checkLayout(design: String) {
        val store = SessionStore(InstrumentationRegistry.getInstrumentation().targetContext, "qa-login-button")
        ui.setContent {
            val density = Density(LocalDensity.current.density, fontScale = 2f)
            CompositionLocalProvider(LocalDensity provides density, LocalDesign provides design) {
                MaterialExpressiveTheme {
                    Box(Modifier.width(288.dp)) {
                        LoginScreen(store, onLogin = {}, loading = false, error = null, restoreSession = false)
                    }
                }
            }
        }
        val action = ui.onNodeWithTag("login-qr-action").assertHasClickAction().performScrollTo()
        val button = action.fetchSemanticsNode().boundsInRoot
        val icon = ui.onNodeWithTag("login-qr-icon", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val label = ui.onNodeWithText(Words.BigQrSignInButton.text, useUnmergedTree = true)
        val bounds = label.fetchSemanticsNode().boundsInRoot
        val layouts = mutableListOf<TextLayoutResult>()
        label.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> assertTrue(read(layouts)) }
        val layout = layouts.single()
        assertTrue("$design label must wrap and fit", layout.lineCount > 1 && !layout.hasVisualOverflow)
        val space = with(ui.density) { 8.dp.toPx() }
        val tolerance = with(ui.density) { 1.5.dp.toPx() }
        assertTrue("$design icon and label gap", abs(bounds.left - icon.right - space) <= tolerance)
        assertTrue("$design horizontal centring", abs(icon.left - button.left - (button.right - bounds.right)) <= tolerance)
        assertTrue("$design vertical icon centring", abs(icon.center.y - button.center.y) <= tolerance)
        assertTrue("$design vertical text centring", abs(bounds.center.y - button.center.y) <= tolerance)
        for (line in 0 until layout.lineCount) {
            val center = bounds.left + (layout.getLineLeft(line) + layout.getLineRight(line)) / 2f
            assertTrue("$design horizontal line centring", abs(center - bounds.center.x) <= tolerance)
        }
    }
}
