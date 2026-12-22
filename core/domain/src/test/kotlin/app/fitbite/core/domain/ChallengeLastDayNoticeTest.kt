package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChallengeLastDayNoticeTest {
    private fun c(type: Challenge.Type, start: Long) = Challenge(
        id = type.name, type = type, startDay = start, days = 7, ownerUid = "a",
        members = listOf(Challenge.Member("a", "我", emptySet())),
    )

    @Test fun notice() {
        assertNull(Challenge.lastDayNotice(listOf(c(Challenge.Type.WATER, 100L)), 105L))
        assertEquals("「一起喝水」挑戰今天最後一天，一起撐完 💪", Challenge.lastDayNotice(listOf(c(Challenge.Type.WATER, 100L)), 106L))
    }
}
