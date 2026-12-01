package ru.mesh.foss

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.data.LocalClubStore
import ru.mesh.foss.data.model.LocalClub
import java.util.UUID

class LocalClubStoreTest {
    @Test fun editsPersistForOneStudentAndDemoKeepsItsOwnClubs() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "test_clubs_${UUID.randomUUID()}"
        val prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE)
        val store = LocalClubStore(prefs)
        try {
            val club = LocalClub("club", "Chess", setOf(3))
            val saved = store.save("student-a", false, club)
            assertEquals(listOf(club), saved)
            assertTrue(store.read("student-b", false).isEmpty())
            assertTrue(store.read("student-a", true).isEmpty())
            store.save("student-a", true, club.copy(title = "Demo"))
            val edited = club.copy(days = setOf(2, 4), enabled = false)
            store.save("student-a", false, edited)
            assertEquals(listOf(edited), LocalClubStore(prefs).read("student-a", false))
            assertTrue(store.delete("student-a", false, club.id).isEmpty())
            assertEquals("Demo", store.read("student-a", true).single().title)
        } finally {
            context.deleteSharedPreferences(file)
        }
    }
}
