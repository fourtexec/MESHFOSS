package ru.mesh.foss.core.portfolio

import org.junit.Assert.assertEquals
import org.junit.Test

class PortfolioTextTest {

    @Test
    fun `numbers are trimmed without trailing zeros`() {
        assertEquals("4", PortfolioText.number(4.0))
        assertEquals("4.25", PortfolioText.number(4.25))
        assertEquals("4.5", PortfolioText.number(4.50))
        assertEquals("—", PortfolioText.number(null))
    }

    @Test
    fun `percent uses one fraction digit`() {
        assertEquals("87.5%", PortfolioText.percent(87.5))
        assertEquals("—", PortfolioText.percent(null))
    }

    @Test
    fun `score handles numbers and text rewards`() {
        assertEquals("18 / 20", PortfolioText.score("18", 20.0))
        assertEquals("18", PortfolioText.score("18", null))
        assertEquals("Победитель", PortfolioText.score("Победитель", 20.0))
        assertEquals(null, PortfolioText.score(null, 20.0))
        assertEquals(null, PortfolioText.score("  ", 20.0))
    }

    @Test
    fun `dates fall back to dash when missing`() {
        assertEquals("—", PortfolioText.date(null))
        assertEquals("29.11.2026", PortfolioText.date("2026-11-29T10:00:00Z"))
    }
}
