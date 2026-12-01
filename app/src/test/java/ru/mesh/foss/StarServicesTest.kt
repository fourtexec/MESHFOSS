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
        assertTrue(gift.canSend(profile, person.copy(id = 7, accepts = false)))
        assertFalse(gift.canSend(profile, person.copy(accepts = null)))
        assertFalse(gift.canSend(profile, person.copy(accepts = false)))
        assertFalse(gift.canSend(profile.copy(balance = null), person))
        assertTrue(matchesGiftTier(201, 3))
        assertFalse(matchesGiftTier(null, 1))
    }

    @Test fun giftFeedRespectsPrivateOrUnknownSendingMode() {
        for (payload in listOf("""{"content":[{"name":"Gift"}],"data":null}""", """{"items":[{"name":"Gift"}]}""")) {
            assertEquals("Gift", gson.fromJson(payload, StarHistory::class.java).gifts.single().name)
        }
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

    @Test fun rewardArtworkUsesThePublicSchoolHostAndThePreviewServesBothMediaTypes() {
        val client = MeshClient(previewMode = true)
        val star = client.getGifts().first()
        client.getSchoolImage(requireNotNull(star.image)).use { assertEquals("image/png", it.contentType().toString()) }
        client.getSchoolImage(requireNotNull(star.animation)).use {
            assertEquals("image/webp", it.contentType().toString())
            assertTrue(it.bytes().toString(Charsets.ISO_8859_1).contains("ANIM"))
        }
        for (invalid in listOf("https://school.mos.ru.example.org/a", "http://school.mos.ru/a", "https://u@school.mos.ru/a")) {
            assertTrue(runCatching { client.getSchoolImage(invalid) }.exceptionOrNull() is IllegalArgumentException)
        }
    }

    @Test fun demoModelsAwardsAndGiftPurchasesWithoutSharedState() {
        val client = MeshClient(previewMode = true)
        val pupil = client.getStarProfile(PreviewMockInterceptor.PREVIEW_PERSON_ID)
        val id = requireNotNull(pupil.id)
        val schoolClass = client.getStarClasses(1).single()
        val uid = requireNotNull(schoolClass.uid)
        val mate = client.getClassmates(uid).single()
        assertEquals(mate, client.getStarPerson(" demo-friend "))
        assertEquals(20, client.getStarRanking(uid, "2026-11-01", "2026-11-30", 1).single().spent)
        assertEquals("Комета", client.getStarHistory(id, false, 1).single().name)
        val available = client.getStarWorks(id, 7, false, 1).single()
        assertTrue(available.claimable)
        assertEquals(available, client.getStarWork(id, requireNotNull(available.id)))
        assertFalse(client.getStarWorks(id, 7, true, 1).single().claimable)
        assertTrue(client.getEnrolledClubs(PreviewMockInterceptor.PREVIEW_STUDENT_ID).isNotEmpty())
        client.claimStarWork(pupil, available)
        assertFalse(client.getStarWork(id, requireNotNull(available.id)).claimable)
        assertTrue(runCatching { client.claimStarWork(pupil, available) }.isFailure)
        fun current() = client.getStarProfile(PreviewMockInterceptor.PREVIEW_PERSON_ID)
        assertEquals(110, current().balance)
        client.claimDailyGift(current())
        assertFalse(current().dailyGift == true)
        assertTrue(runCatching { client.claimDailyGift(pupil) }.isFailure)
        val boat = client.getGifts().single { it.id == "demo-boat" }
        client.sendStarGift(current(), boat, mate, "Спасибо", true)
        assertEquals(195, current().balance)
        assertFalse(client.getGifts().any { it.id == boat.id })
        val sent = client.getStarHistory(id, true, 1).first()
        assertEquals("Спасибо", sent.comment)
        assertEquals("PRIVATE", sent.mode)
        assertNull(sent.visiblePerson(false))
        assertEquals("Демо-участник", sent.visiblePerson(true))
        assertTrue(runCatching { client.sendStarGift(pupil, boat, mate, "", false) }.isFailure)
        assertEquals(195, current().balance)
        val self = client.getStarPerson("demo-self")
        val star = client.getGifts().first()
        client.sendStarGift(current(), star, self, "", false)
        assertEquals(star.title, client.getStarHistory(id, false, 1).first().name)
        assertEquals(185, current().balance)
        assertTrue(client.getStarHistory(id, false, 2).isEmpty())
        val isolated = MeshClient(previewMode = true)
        assertEquals(90, isolated.getStarProfile(PreviewMockInterceptor.PREVIEW_PERSON_ID).balance)
        assertTrue(isolated.getStarHistory(id, true, 1).isEmpty())
    }
}
