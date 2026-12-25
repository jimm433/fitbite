package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherTalkChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "你最喜歡什麼樣的天氣呢？⛅"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 16))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 16))
        assertTrue(WeeklyRecap.message(3, 0, 0, weatherTalks = 2).contains("跟好友聊喜歡的天氣 2 次 ⛅"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("聊喜歡的天氣"))
    }
}
