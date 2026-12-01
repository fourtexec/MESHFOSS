package ru.mesh.foss

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.OfflineDiary
import ru.mesh.foss.data.model.*
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

class SchoolContractTest {
    @get:Rule val temp = TemporaryFolder()
    private val calls = CopyOnWriteArrayList<DemoMeshServer.Request>()
    private lateinit var server: DemoMeshServer

    private fun start(respond: (DemoMeshServer.Request) -> DemoMeshServer.Reply?) {
        server = DemoMeshServer(tokenLifetime = 100, onRequest = { request ->
            calls += request
            respond(request)
        })
        server.start()
    }

    private fun client(profile: String = "17", diary: OfflineDiary? = null, refresh: Boolean = false) =
        MeshClient(baseUrl = server.baseUrl(), token = DemoMeshServer.DEMO_TOKEN, profileId = profile,
            autoRefresh = refresh, offlineDiary = diary, timeoutMs = 3000)

    @After fun close() { if (::server.isInitialized) server.stop() }

    private val DemoMeshServer.Request.url get() = ("http://127.0.0.1" + target).toHttpUrl()

    @Test fun gradebookKeepsRepeatedFormsAndUsesOnlyOneYearSelector() {
        start { DemoMeshServer.Reply(text = """{"years":[],"semesters":[]}""") }
        val client = client()
        client.getGradebook("81", listOf("EXAM", "TEST"), null)
        client.getGradebook("81", listOf("COURSE_WORK"), 2025)
        val current = calls[0]
        val previous = calls[1]
        assertEquals(2, calls.size)
        assertTrue(calls.all { it.method == "GET" && it.url.encodedPath == "/api/profeducation/family/mobile/v1/attestation" })
        assertTrue(calls.all { it.subsystem == "familypom" && it.profile == "17" && it.url.queryParameter("student_id") == "81" })
        assertEquals(listOf("EXAM", "TEST"), current.url.queryParameterValues("attestation_forms"))
        assertEquals("true", current.url.queryParameter("is_current_year"))
        assertNull(current.url.queryParameter("academic_year_id"))
        assertEquals(listOf("COURSE_WORK"), previous.url.queryParameterValues("attestation_forms"))
        assertEquals("2025", previous.url.queryParameter("academic_year_id"))
        assertNull(previous.url.queryParameter("is_current_year"))
    }

    @Test fun refusedStudentCardNeverFallsBackToAnotherProfile() {
        start { call ->
            if (call.profile == "31") DemoMeshServer.Reply(text = """{"ttl_seconds":9}""")
            else DemoMeshServer.Reply(status = 403)
        }
        assertEquals(9, client("31").getStudentCardQr("41").ttlSeconds)
        val failure = runCatching { client("32").getStudentCardQr("42") }.exceptionOrNull()
        assertEquals(403, (failure as MeshCore.MeshError).status)
        assertEquals(listOf("31" to "41", "32" to "42"), calls.map { it.profile to it.url.queryParameter("student_id") })
        assertTrue(calls.all { it.method == "POST" && it.url.encodedPath.endsWith("/student-card/qr") })
    }

    @Test fun privateGiftUsesOneRecipientAndIsNotReplayedAfterAuthorizationFailure() {
        start { DemoMeshServer.Reply(status = 401) }
        val gift = SchoolGift("Демо", null, 2, "demo-gift", 1)
        val owner = StarProfile(7, null, 10, null, null, null, null)
        val recipient = StarPerson(8, "Демо", null, true, true, false)
        val failure = runCatching { client(refresh = true).sendStarGift(owner, gift, recipient, "Спасибо", true) }.exceptionOrNull()
        assertEquals(401, (failure as MeshCore.MeshError).status)
        val call = calls.single()
        assertEquals("POST", call.method)
        assertEquals("/api/gamification/v1/profiles/7/rewards/demo-gift", call.url.encodedPath)
        val body = JSONObject(call.body)
        assertEquals("PRIVATE", body.getString("sendingMode"))
        assertEquals("Спасибо", body.getString("comment"))
        val ids = body.getJSONArray("recipientProfileIds")
        assertEquals(1, ids.length())
        assertEquals(8, ids.getInt(0))
    }

    @Test fun giftCatalogueIncludesTheNextPageAndStopsWhenTheServerRepeatsIt() {
        start { request ->
            val page = JSONObject(request.body).getJSONObject("pagination").getInt("pageNumber")
            val start = if (page == 1) 0 else 50
            val rows = (start until start + 50).joinToString(",") { """{"id":"gift-$it","points":$it}""" }
            DemoMeshServer.Reply(text = """{"content":[$rows]}""")
        }
        val catalogue = client().getGiftCatalogue()
        assertEquals(100, catalogue.size)
        assertTrue(catalogue.any { it.id == "gift-99" && matchesGiftTier(it.cost, 2) })
        assertEquals(3, calls.size)
    }

    @Test fun giftPurchaseIsNotReplayedAfterRetryableServerError() {
        start { DemoMeshServer.Reply(status = 503, headers = mapOf("Retry-After" to "0")) }
        val gift = SchoolGift("Демо", null, 2, "demo-gift", 1)
        val owner = StarProfile(7, null, 10, null, null, null, null)
        val self = StarPerson(7, null, null, null, null, null)
        val failure = runCatching { client(refresh = true).sendStarGift(owner, gift, self, "", false) }.exceptionOrNull()
        assertEquals(503, (failure as MeshCore.MeshError).status)
        assertEquals(1, calls.size)
    }

    @Test fun missingSurveyAndPermissionErrorAreDifferentOutcomes() {
        start { call ->
            if (call.url.queryParameter("student_person_id") == "student-one") DemoMeshServer.Reply(status = 404)
            else DemoMeshServer.Reply(status = 403)
        }
        val client = client()
        assertNull(client.getSelfSurvey("student-one", 22, 7, 91))
        val error = runCatching { client.getSelfSurvey("student-two", 22, 7, 91) }.exceptionOrNull()
        assertEquals(403, (error as MeshCore.MeshError).status)
        assertTrue(calls.all { it.method == "GET" && it.url.queryParameter("period_id") == "7" &&
            it.url.queryParameter("organization_id") == "91" })
    }

    @Test fun loadingCdzResultsOnlyReadsAndOneMissingResultDoesNotDiscardOthers() {
        start { call ->
            val context = call.url.queryParameter("context").orEmpty()
            if (context.contains("readable-demo")) DemoMeshServer.Reply(text = """{"items":[]}""")
            else DemoMeshServer.Reply(status = 404)
        }
        val hw = JSONObject("""{"homeworkEntryId":"42","materials":[
            {"isCdz":true,"uuid":"readable-demo"},{"isCdz":true,"uuid":"unavailable-demo"},
            {"isCdz":false,"uuid":"ordinary-attachment"}]}""")
        val results = client().getCdzStatus(hw, "own-student")
        assertNotNull(results.getJSONObject("readable-demo").optJSONObject("result"))
        assertTrue(results.getJSONObject("unavailable-demo").getString("resultError").isNotBlank())
        assertFalse(results.has("ordinary-attachment"))
        assertEquals(2, calls.size)
        assertTrue(calls.all { it.method == "GET" && it.url.encodedPath == MeshCore.Paths.LRS_RESULTS })
    }

    @Test fun anExplicitDenialInvalidatesOnlyTheAffectedAccountsOfflinePage() {
        val deny = AtomicInteger(0)
        start { call -> if (call.profile == "17" && deny.get() != 0) DemoMeshServer.Reply(status = 403) else null }
        val diary = OfflineDiary(temp.newFolder()) { "same-student" }
        val first = client("17", diary)
        val second = client("18", diary)
        val day = "2026-10-12"
        first.getSchedule("same-student", day)
        val saved = second.getSchedule("same-student", day).toString()
        deny.set(1)
        val permission = runCatching { first.getSchedule("same-student", day) }.exceptionOrNull()
        assertEquals(403, (permission as MeshCore.MeshError).status)
        assertFalse(diary.showingSavedData.value)
        server.stop()
        assertTrue(runCatching { first.getSchedule("same-student", day) }.exceptionOrNull() is MeshCore.MeshError)
        assertEquals(saved, second.getSchedule("same-student", day).toString())
        assertTrue(diary.showingSavedData.value)
    }
}
