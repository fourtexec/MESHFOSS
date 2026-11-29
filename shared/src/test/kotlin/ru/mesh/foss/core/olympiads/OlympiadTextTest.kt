package ru.mesh.foss.core.olympiads

import com.google.gson.GsonBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.mesh.foss.data.model.OlympiadOverviewResponse

class OlympiadTextTest {

    @Test
    fun `html description becomes plain text`() {
        assertEquals("Первая\nВторая & третья", OlympiadText.plainDescription("<p>Первая</p><p>Вторая &amp; третья</p>"))
        assertEquals("А\nБ", OlympiadText.plainDescription("А<br>Б"))
    }

    @Test
    fun `json rich text description is flattened`() {
        val raw = """{"blocks":[{"text":"Первая"},{"text":"Вторая"}]}"""
        assertEquals("Первая\nВторая", OlympiadText.plainDescription(raw))
        assertEquals("", OlympiadText.plainDescription(null))
        assertEquals("", OlympiadText.plainDescription("  "))
    }

    @Test
    fun `dates are formatted for ru locale`() {
        assertEquals("29.11.2026", OlympiadText.formatDate("2026-11-29T10:00:00Z"))
        assertTrue(OlympiadText.formatDateTime("2026-11-29T10:00:00Z").startsWith("29.11.2026"))
        assertEquals("—", OlympiadText.formatDate(null))
    }

    @Test
    fun `attempt link parses direct and launcher urls`() {
        val direct = "https://uchebnik.mos.ru/contests/challenge/123/attempt/456"
        val ids = OlympiadAttemptLink.parse(direct)!!
        assertEquals(123L, ids.challengeId)
        assertEquals(456L, ids.attemptId)

        val launcher = "https://school.mos.ru/launcher?activity_url=" +
            "https%3A%2F%2Fuchebnik.mos.ru%2Fcontests%2Fchallenge%2F123%2Fattempt%2F456"
        assertEquals(ids, OlympiadAttemptLink.parse(launcher))
        assertNull(OlympiadAttemptLink.parse("https://school.mos.ru/"))
        assertNull(OlympiadAttemptLink.parse(null))
    }

    @Test
    fun `filters default to current year and support removal`() {
        val filters = OlympiadFilters()
        assertTrue(filters.years.contains(currentOlympiadYear()))
        val updated = filters.copy(subjectIds = setOf("a", "b"))
        assertTrue(updated.hasActive)
        assertEquals(setOf("b"), updated.withoutSubject("a").subjectIds)
    }

    @Test
    fun `overview response is parsed by gson`() {
        val raw = """
            {
              "hiddenTotal": 3,
              "page": {
                "totalElements": 3,
                "content": [
                  {"id": {"value": "c-1"}, "contestName": "Тестовая", "subjectIds": ["s1"]},
                  {"contestId": "c-2", "contestName": "Вторая"},
                  null
                ]
              }
            }
        """.trimIndent()
        val response = GsonBuilder().create().fromJson(raw, OlympiadOverviewResponse::class.java)
        assertEquals(3, response.total)
        assertEquals("c-1", response.items[0].resolvedContestId)
        assertEquals("c-2", response.items[1].resolvedContestId)
    }
}
