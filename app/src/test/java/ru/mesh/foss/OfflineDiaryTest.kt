package ru.mesh.foss

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.OfflineDiary

class OfflineDiaryTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun reopensOnlyTheSamePageForTheSameStudentUntilLogout() {
        var owner = "1"
        val diary = OfflineDiary(temp.newFolder()) { owner }
        val server = DemoMeshServer()
        server.start()
        val client = MeshClient(baseUrl = server.baseUrl(), token = DemoMeshServer.DEMO_TOKEN, profileId = owner,
            autoRefresh = false, offlineDiary = diary)
        val date = "2026-10-12"
        val original = try { client.getSchedule(owner, date).toString() } finally { server.stop() }
        assertFalse(diary.showingSavedData.value)
        assertEquals(original, client.getSchedule(owner, date).toString())
        assertTrue(diary.showingSavedData.value)
        assertTrue(runCatching { client.getSchedule(owner, "2026-10-14") }.isFailure)
        owner = "another-student"
        assertTrue(runCatching { client.getSchedule("1", date) }.isFailure)
        owner = "1"
        diary.clear()
        assertFalse(diary.showingSavedData.value)
        assertTrue(runCatching { client.getSchedule(owner, date) }.isFailure)
    }

    @Test fun excludesSessionsUploadsAndAttempts() {
        assertTrue(OfflineDiary.eligible(MeshCore.Paths.SCHEDULE))
        assertFalse(OfflineDiary.eligible(MeshCore.Paths.PROFILE))
        assertFalse(OfflineDiary.eligible("/api/ej/attachments/v1/student_work"))
        assertFalse(OfflineDiary.eligible("/api/attempts/1"))
    }
}
