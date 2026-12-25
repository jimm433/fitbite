package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScentTalkChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "你最喜歡什麼香味呢？🌸"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 10))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 10))
        assertTrue(WeeklyRecap.message(3, 0, 0, scentTalks = 2).contains("跟好友聊喜歡的香味 2 次 🌸"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("香味"))
    }
}
