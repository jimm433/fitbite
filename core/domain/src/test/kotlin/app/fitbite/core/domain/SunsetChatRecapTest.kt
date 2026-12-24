package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SunsetChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "今天的天空你看了嗎？好美 🌇"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 18))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 9))
        assertTrue(WeeklyRecap.message(3, 0, 0, sunsets = 2).contains("和好友一起看夕陽 2 次 🌇"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("夕陽"))
    }
}
