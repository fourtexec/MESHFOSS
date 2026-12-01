package ru.mesh.foss

import com.google.gson.Gson
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import ru.mesh.foss.core.*
import ru.mesh.foss.data.model.CalendarWeek
import ru.mesh.foss.data.model.LessonDetails

class CollegeDayTest {
    private fun slot(subject: String, start: String, end: String, source: String = "PLAN", cancelled: Boolean = false) =
        CollegePeriodSlot(subject, start, end, source, cancelled)

    @Test fun consecutiveHalvesCountOnceAndIgnoreActivitiesAndCancellations() {
        val day = collegeDay(listOf(
            slot("Физика", "12:00", "13:25"), slot(" Алгебра ", "10:00", "10:45"),
            slot("алгебра", "10:55", "11:40"), slot("Физика", "08:00", "09:30", cancelled = true),
            slot("Театр", "08:00", "09:30", "AE"), slot("Хор", "09:00", "09:55", "EC"),
            slot("Практикум", "15:00", "16:00", "LOCAL_CLUB")))
        assertEquals(2, day.pairs)
        assertEquals(2, day.arrival)
        assertTrue(day.shortDay)
    }

    @Test fun adjacentDifferentSubjectsLongGapsAndLongLessonsStaySeparate() {
        val day = collegeDay(listOf(slot("A","13:00","13:45"), slot("B","13:50","14:35"),
            slot("B","14:51","15:36"), slot("B","15:40","16:39")))
        assertEquals(4, day.pairs)
        assertEquals(3, day.arrival)
        assertFalse(day.shortDay)
        assertNull(collegeDay(listOf(slot("A","", ""))).arrival)
        assertEquals(4, collegeDay(listOf(slot("A","14:00","15:00"))).arrival)
        assertEquals(0, collegeDay(emptyList()).pairs)
    }

    @Test fun weekUsesConfirmedCalendarFieldsAndGroupsInLocalLessonDate() {
        val week = Gson().fromJson("""{"response":[
            {"subject_name":"A","source":"PLAN","start_at":"2026-12-01T10:00:00+03:00","finish_at":"2026-12-01T10:45:00+03:00"},
            {"subject_name":"A","source":"PLAN","start_at":"2026-12-01T10:50:00+03:00","finish_at":"2026-12-01T11:35:00+03:00"},
            {"subject_name":"B","source":"PLAN","start_at":"2026-12-02T08:30:00+03:00","cancelled":true}]}""", CalendarWeek::class.java)
        val days = collegeWeek(week.events.orEmpty())
        assertEquals(CollegeDay(1,2), days["2026-12-01"])
        assertEquals(CollegeDay(0,null), days["2026-12-02"])
    }

    @Test fun lessonUsesBuildingNameAndKeepsTheRoomDistinct() {
        val raw = JSONObject("""{"activities":[{"begin_time":"10:00","end_time":"11:30",
            "lesson":{"subject_name":"Учебная практика","building_name":"Учебный корпус","room_number":"201"}}]}""")
        val item = MeshCore.normalizeSchedule(raw, "2026-12-01").getJSONObject(0)
        val details = Gson().fromJson("""{"building_name":" Корпус практики "}""", LessonDetails::class.java)
        assertEquals("Учебный корпус", item.getString("building"))
        assertTrue(item.getString("room").contains("201"))
        assertEquals("Корпус практики", collegeBuilding(details.building, item.getString("building")))
        assertEquals("Учебный корпус", collegeBuilding(" ", item.getString("building")))
        assertNull(collegeBuilding(null, "null"))
    }
}
