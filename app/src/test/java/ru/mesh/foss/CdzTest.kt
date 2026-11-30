package ru.mesh.foss

import ru.mesh.foss.core.MeshCdz
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.core.UiLanguage
import ru.mesh.foss.data.MeshClient

import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.TimeZone

/**
 * ЦДЗ: разбор ответов по docs/mesh-cdz-api.md (§3–§7) и сквозной сценарий
 * на демо-сервере. Данные синтетические.
 */
class CdzTest {

    @Before
    fun russian() = UiLanguage.select("ru")

    // ------------------------------------------------------------ разбор ----

    private val homeworkJson = """
        {
          "type": "oo",
          "description": "Продолжение устного опроса + цдз",
          "materials": [
            { "uuid": "aaaa-1", "type": "fizikon_module", "selected_mode": "execute",
              "type_name": "Облако знаний", "title": "Воздух и его состав",
              "urls": [], "action_id": 1, "action_name": "Пройти" },
            { "uuid": "aaaa-2", "type": "test_spec_binding", "selected_mode": "execute",
              "type_name": "Тестовая спецификация (Тест)", "title": "Входное тестирование",
              "urls": [ { "type": "view", "url": "https://uchebnik.mos.ru/exam/challenge/1" } ],
              "action_id": 1, "action_name": "Пройти" },
            { "type": "attachments", "title": "task.pdf", "urls": [ { "url": "/files/task.pdf" } ] }
          ],
          "homework_entry_student_id": 5000000000,
          "homework_entry_id": 100,
          "subject_name": "Химия",
          "date_prepared_for": "2026-11-24T00:00:00",
          "is_done": false
        }
    """.trimIndent()

    @Test
    fun `ДЗ различает homework_entry_id и homework_entry_student_id`() {
        val hw = MeshCore.normalizeHomework(JSONObject(homeworkJson))
        assertEquals("100", hw.getString("homeworkEntryId"))
        assertEquals("5000000000", hw.getString("entryStudentId"))
    }

    @Test
    fun `ЦДЗ помечаются, вложения — нет, прямых ссылок у ЦДЗ нет`() {
        val materials = MeshCore.normalizeHomework(JSONObject(homeworkJson)).getJSONArray("materials")
        val fizikon = materials.getJSONObject(0)
        val test = materials.getJSONObject(1)
        val file = materials.getJSONObject(2)
        assertTrue(fizikon.getBoolean("isCdz"))
        assertTrue(test.getBoolean("isCdz"))
        assertFalse(file.getBoolean("isCdz"))
        assertEquals("Самостоятельная работа", fizikon.getString("typeName"))
        assertEquals("Тематический тест", test.getString("typeName"))
        // Цифровое задание отображается в режиме чтения.
        assertEquals("", test.getString("url"))
        assertEquals("execute", test.getString("selectedMode"))
        assertTrue(file.getString("url").endsWith("/files/task.pdf"))
    }

    @Test
    fun `Карточка ЦДЗ берёт описание из дневника`() {
        val input = JSONObject(homeworkJson)
        input.getJSONArray("materials").getJSONObject(0).put("partner", JSONObject().put("name", "Демо"))
            .put("description", "Демонстрационный материал")
        val item = MeshCore.normalizeHomework(input).getJSONArray("materials").getJSONObject(0)
        assertEquals("Демо", item.getString("partnerName"))
        assertEquals("Демонстрационный материал", item.getString("description"))
    }

    @Test
    fun `контекст LRS — work_type строкой, work_id числом`() {
        val context = JSONObject(MeshCdz.lrsContext("aaaa-2", "person-uuid", "100"))
        assertEquals("aaaa-2", context.getString("material_id"))
        assertEquals("person-uuid", context.getString("person_id"))
        assertEquals("1", context.get("work_type"))
        assertEquals(100L, (context.get("work_id") as Number).toLong())
    }

    @Test
    fun `пустой LRS — не выполнено`() {
        val result = MeshCdz.normalizeLrsResults(JSONObject().put("content", JSONArray()))
        assertFalse(result.getBoolean("done"))
        assertEquals("Не выполнено", MeshCdz.statusText(result))
        assertEquals("", MeshCdz.scoreText(result))
    }

    @Test
    fun `LRS — выполнено, баллы по заданиям, ссылка на результат`() {
        val json = JSONObject(
            """
            { "content": [
              { "result_id": 1, "final": false, "status": 1, "started_at": "2026-11-21T10:00:00Z", "items": [] },
              { "result_id": 2, "final": true, "status": 2, "success": true,
                "started_at": "2026-11-20T15:39:29.694538Z", "duration": 106,
                "recommended_mark": 1, "recommended_mark_scale": 1,
                "score": null, "max_score": null,
                "url_details": "https://uchebnik.mos.ru/exam/challenge/1/attempt/2",
                "items": [ { "score": 1, "max_score": 1 } ] }
            ], "totalElements": 2 }
            """.trimIndent()
        )
        val result = MeshCdz.normalizeLrsResults(json)
        assertTrue(result.getBoolean("done"))
        assertEquals(2, result.getInt("attempts"))
        assertEquals(1.0, result.getDouble("score"), 0.0)
        assertEquals(1.0, result.getDouble("maxScore"), 0.0)
        assertEquals("https://uchebnik.mos.ru/exam/challenge/1/attempt/2", result.getString("resultUrl"))
        // Москва: UTC+3 → 18:39, как в веб-дневнике.
        assertEquals(
            "Выполнено 20 ноя в 18:39 за 1 м 46 с",
            MeshCdz.statusText(result, TimeZone.getTimeZone("Europe/Moscow"))
        )
        assertEquals("1/1 баллов", MeshCdz.scoreText(result))
    }

    @Test
    fun `незавершённая попытка — начато`() {
        val json = JSONObject().put(
            "content",
            JSONArray().put(JSONObject().put("final", false).put("status", 1).put("started_at", "2026-11-21T10:00:00Z"))
        )
        val result = MeshCdz.normalizeLrsResults(json)
        assertFalse(result.getBoolean("done"))
        assertEquals("Начато, не завершено", MeshCdz.statusText(result))
    }

    @Test
    fun `длительность`() {
        assertEquals("1 м 46 с", MeshCdz.formatDuration(106))
        assertEquals("40 с", MeshCdz.formatDuration(40))
        assertEquals("1 ч 2 м", MeshCdz.formatDuration(3720))
        assertEquals("2 м", MeshCdz.formatDuration(120))
    }

    @Test
    fun `разбор времени ISO-8601`() {
        assertEquals(0L, MeshCdz.parseInstant("1970-01-01T00:00:00Z"))
        assertEquals(0L, MeshCdz.parseInstant("1970-01-01T03:00:00.123+03:00"))
        assertEquals(null, MeshCdz.parseInstant("вчера"))
    }

    // ---------------------------------------------------- демо-сервер ----

    private var server: DemoMeshServer? = null

    @After
    fun stop() {
        server?.stop()
    }

    private fun demoClient(): MeshClient {
        val demo = DemoMeshServer(seed = 7L, classSize = 26, tokenLifetime = 50)
        val port = demo.start()
        server = demo
        return MeshClient(
            baseUrl = "http://127.0.0.1:$port",
            token = DemoMeshServer.DEMO_TOKEN,
            timeoutMs = 5_000
        )
    }

    @Test
    fun `сквозной сценарий ЦДЗ на демо-сервере`() {
        val client = demoClient()
        val today = MeshCore.today()
        val homework = client.getHomeworks(null, MeshCore.addDays(today, -10), today)
            .first { hw ->
                val materials = hw.getJSONArray("materials")
                (0 until materials.length()).count { materials.getJSONObject(it).optBoolean("isCdz") } >= 2
            }
        val status = client.getCdzStatus(homework, DemoMeshServer.UUID_ME)
        val materials = homework.getJSONArray("materials")
        val first = status.getJSONObject(materials.getJSONObject(0).getString("uuid"))
        val second = status.getJSONObject(materials.getJSONObject(1).getString("uuid"))

        assertTrue(first.getJSONObject("result").getBoolean("done"))
        assertEquals("4/5 баллов", MeshCdz.scoreText(first.getJSONObject("result")))
        assertFalse(second.getJSONObject("result").getBoolean("done"))

        val before = client.requestCount
        assertFalse(MeshCdz.isViewableMedia(materials.getJSONObject(0)))
        assertTrue(runCatching { client.setOrdinaryHomeworkDone(homework, true) }.isFailure)
        assertEquals(before, client.requestCount)
    }
}
