package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YouthDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun augustTwelfth() {
        assertEquals(FriendInteraction.YOUTH_DAY, FriendInteraction.holidayOn(d(2027, 8, 12)))
        assertEquals("一起保持活力 ✨", FriendInteraction.mirrorLabel(FriendInteraction.YOUTH_DAY))
        assertTrue("今天國際青年日，最近有什麼想嘗試的新事情嗎？✨" in ChatQuickLines.forFriend(null, d(2027, 8, 12), 12))
    }
}
