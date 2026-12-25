package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StargazeChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "你那邊今晚看得到月亮嗎？🌙"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 20))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 20))
        assertTrue(WeeklyRecap.message(3, 0, 0, stargazes = 2).contains("揪好友看星星 2 次 🌙"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("星星"))
    }
}
