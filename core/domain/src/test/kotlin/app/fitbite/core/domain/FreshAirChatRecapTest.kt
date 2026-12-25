package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreshAirChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "早安！今天窗外天氣怎麼樣？🪟"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 8))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 12))
        assertTrue(WeeklyRecap.message(3, 0, 0, freshAirs = 3).contains("揪好友開窗透透氣 3 次 🪟"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("開窗"))
    }
}
