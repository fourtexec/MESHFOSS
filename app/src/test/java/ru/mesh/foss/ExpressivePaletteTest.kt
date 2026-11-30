package ru.mesh.foss

import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.ui.AppTheme
import ru.mesh.foss.ui.Design

class ExpressivePaletteTest {
    @Test fun implicitPaletteFollowsDesignAndSavedChoicesSurviveChanges() {
        assertEquals(AppTheme.EXPRESSIVE_ID, AppTheme.resolvedId(null, Design.PLAIN))
        assertEquals("midnight", AppTheme.resolvedId(null, Design.LIQUID))
        for (design in listOf(Design.PLAIN, Design.LIQUID)) {
            for (id in AppTheme.ids) assertEquals(id, AppTheme.resolvedId(id, design))
        }
    }

    @Test fun expressiveContentRolesHaveAccessibleContrastInBothModes() {
        for (dark in listOf(false, true)) {
            val scheme = AppTheme.colors(AppTheme.EXPRESSIVE_ID, null, dark)
            assertEquals(!dark, scheme.surface.luminance() > 0.5f)
            val pairs = listOf(
                scheme.primary to scheme.onPrimary, scheme.primaryContainer to scheme.onPrimaryContainer,
                scheme.secondary to scheme.onSecondary, scheme.secondaryContainer to scheme.onSecondaryContainer,
                scheme.tertiary to scheme.onTertiary, scheme.tertiaryContainer to scheme.onTertiaryContainer,
                scheme.surface to scheme.onSurface, scheme.surfaceContainer to scheme.onSurfaceVariant,
                scheme.surfaceContainerHigh to scheme.onSurfaceVariant, scheme.surface to scheme.primary
            )
            pairs.forEach { (background, foreground) ->
                val a = foreground.luminance()
                val b = background.luminance()
                assertTrue("Insufficient contrast in dark=$dark for $foreground / $background",
                    (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f) >= 4.5f)
            }
        }
    }
}
