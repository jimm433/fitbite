package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "你最喜歡哪個季節呢？🍂"
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 17))
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 17))
        assertTrue(WeeklyRecap.message(3, 0, 0, seasons = 2).contains("跟好友聊喜歡的季節 2 次 🍂"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("季節"))
    }
}
