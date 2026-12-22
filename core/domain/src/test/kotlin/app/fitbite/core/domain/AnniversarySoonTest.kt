package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnniversarySoonTest {
    @Test fun milestoneWithinAWeek() {
        assertEquals("🎈 再 3 天就是成為好友第 100 天", FriendDays.upcomingLine(97))
        assertNull(FriendDays.upcomingLine(80))
        assertNull(FriendDays.upcomingLine(null))
    }

    @Test fun yearAnniversary() {
        assertEquals("🎈 再 2 天就滿 1 年了", FriendDays.upcomingLine(364))
    }
}
