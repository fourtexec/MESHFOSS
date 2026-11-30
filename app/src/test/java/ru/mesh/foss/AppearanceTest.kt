package ru.mesh.foss

import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.feature.settings.Appearance
import ru.mesh.foss.feature.settings.wallpaperSampleSize

class AppearanceTest {
    @Test fun savedAppearanceValuesStayWithinDisplayAndParticleLimits() {
        val saved = Appearance(wallpaper = "../photo.jpg", blur = Float.NaN, dim = 2f, speed = -20f,
            count = 1600, startTab = "removed", size = Float.POSITIVE_INFINITY, cardOpacity = 0f).sanitized()
        assertNull(saved.wallpaper)
        assertEquals(0f, saved.blur, 0f)
        assertEquals(.9f, saved.dim, 0f)
        assertEquals(.4f, saved.cardOpacity, 0f)
        assertEquals(15f, saved.speed, 0f)
        assertEquals(150, saved.count)
        assertEquals(1f, saved.size, 0f)
        assertEquals("dashboard", saved.startTab)
        val name = "wallpaper_6624b127-1617-4847-baaf-0fc0dfa3a820.jpg"
        val valid = Appearance(wallpaper = name, startTab = "schedule").sanitized()
        assertEquals(name, valid.wallpaper)
        assertEquals("schedule", valid.startTab)
    }

    @Test fun importedImagesAreBoundedBeforeDecode() {
        assertEquals(1, wallpaperSampleSize(50, 30))
        assertEquals(2, wallpaperSampleSize(3840, 2160))
        assertEquals(4, wallpaperSampleSize(2160, 7680))
        assertTrue(runCatching { wallpaperSampleSize(-1, 0) }.isFailure)
    }
}
