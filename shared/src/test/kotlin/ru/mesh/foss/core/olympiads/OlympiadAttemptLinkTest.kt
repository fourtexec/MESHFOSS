package ru.mesh.foss.core.olympiads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OlympiadAttemptLinkTest {

    @Test
    fun `uchebnik attempt ids are parsed from direct and launcher links`() {
        val direct = "https://uchebnik.mos.ru/contests/challenge/777/attempt/888"
        val ids = OlympiadAttemptLink.parse(direct)!!
        assertEquals(777L, ids.challengeId)
        assertEquals(888L, ids.attemptId)
        assertEquals(direct, ids.pageUrl)

        val launcher = "https://school.mos.ru/launcher?activity_url=" +
            "https%3A%2F%2Fuchebnik.mos.ru%2Fexam%2Fchallenge%2F777%2Fattempt%2F888"
        assertEquals(ids, OlympiadAttemptLink.parse(launcher))
        assertNull(OlympiadAttemptLink.parse("https://uchebnik.mos.ru/contests"))
    }

    @Test
    fun `programming result ids are parsed from vrlabs links`() {
        val direct = "https://school.mos.ru/vrlabs/informatics/student/olympiad/competition/11/participation/results/22"
        val ids = ProgrammingOlympiadLink.parse(direct)!!
        assertEquals(11L, ids.competitionId)
        assertEquals(22L, ids.assignmentId)

        val launcher = "https://school.mos.ru/launcher?activity_url=" +
            "https%3A%2F%2Fschool.mos.ru%2Fvrlabs%2Finformatics%2Fstudent%2Folympiad%2Fcompetition%2F11%2Fparticipation%2Fresults%2F22"
        val fromLauncher = ProgrammingOlympiadLink.parse(launcher)!!
        assertEquals(ids.competitionId, fromLauncher.competitionId)
        assertEquals(ids.assignmentId, fromLauncher.assignmentId)
        assertTrue(fromLauncher.pageUrl.isNotBlank())
        assertNull(ProgrammingOlympiadLink.parse("https://school.mos.ru/diary"))
    }
}
