package ru.mesh.foss

import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.PreviewMockInterceptor
import ru.mesh.foss.data.model.*

class StarServicesTest {
    private val gson = Gson()
    private val profile = gson.fromJson("""{"id":7,"balance":50}""", StarProfile::class.java)
    private val gift = SchoolGift("Комета", null, 50, "catalogue-123", 1)
    private val person = gson.fromJson("""{"id":8,"firstName":"Демо-участник","isReceiveRewardsAllowed":true}""", StarPerson::class.java)

    @Test fun giftRequiresFundsStockAndRecipientPermission() {
        assertTrue(gift.canSend(profile, person))
        assertFalse(gift.copy(cost = null).canSend(profile, person))
        assertFalse(gift.copy(cost = 51).canSend(profile, person))
        assertFalse(gift.copy(stock = 0).canSend(profile, person))
        assertFalse(gift.canSend(profile, person.copy(id = 7)))
        assertFalse(gift.canSend(profile, person.copy(accepts = null)))
        assertFalse(gift.canSend(profile, person.copy(accepts = false)))
        assertFalse(gift.canSend(profile.copy(balance = null), person))
        assertTrue(matchesGiftTier(201, 3))
        assertFalse(matchesGiftTier(null, 1))
    }

    @Test fun giftFeedRespectsPrivateOrUnknownSendingMode() {
        val receipt = StarReceipt(null, null, "PRIVATE", person, person, null)
        assertNull(receipt.visiblePerson(false))
        assertNull(receipt.copy(mode = null).visiblePerson(false))
        assertEquals("Демо-участник", receipt.copy(mode = "PUBLIC").visiblePerson(false))
        assertEquals("Демо-участник", receipt.visiblePerson(true))
    }

    @Test fun enrolledGroupsAndFreeClubFiltersHandleServerVariants() {
        val group = """[{"group_name":"Шахматы","schedule_string":"Ср"}]"""
        for (data in listOf(group, """{"items":$group}""", """{"groups":$group}""", """{"payload":$group}""")) {
            val result = gson.fromJson(data, EnrolledClubs::class.java).groups.single()
            assertEquals("Шахматы", result.name)
            assertEquals("Ср", result.schedule)
        }
        fun free(data: String) = gson.fromJson(data, SchoolClub::class.java).isFreeClub
        assertTrue(free("""{"typeFinancing":1}"""))
        assertFalse(free("""{"typeFinancing":2}"""))
        assertFalse(free("""{"typeFinancing":1,"payment":{"sumPerLesson":10}}"""))
        assertFalse(free("{}"))
    }

    @Test fun demoServesCurrentPupilDataAndRejectsWrites() {
        val client = MeshClient(previewMode = true)
        val pupil = client.getStarProfile(PreviewMockInterceptor.PREVIEW_PERSON_ID)
        val id = requireNotNull(pupil.id)
        val schoolClass = client.getStarClasses(1).single()
        val uid = requireNotNull(schoolClass.uid)
        val mate = client.getClassmates(uid).single()
        assertEquals(mate, client.getStarPerson("DEMO-FRIEND"))
        assertEquals(20, client.getStarRanking(uid, "2026-11-01", "2026-11-30", 1).single().spent)
        assertEquals("Комета", client.getStarHistory(id, false, 1).single().name)
        val available = client.getStarWorks(id, 7, false, 1).single()
        assertTrue(available.claimable)
        assertEquals(available, client.getStarWork(id, requireNotNull(available.id)))
        assertFalse(client.getStarWorks(id, 7, true, 1).single().claimable)
        assertTrue(client.getEnrolledClubs(PreviewMockInterceptor.PREVIEW_STUDENT_ID).isNotEmpty())
        assertTrue(runCatching { client.claimStarWork(pupil, available) }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(runCatching { client.sendStarGift(pupil, gift, mate, "", false) }.exceptionOrNull() is IllegalArgumentException)
    }
}
