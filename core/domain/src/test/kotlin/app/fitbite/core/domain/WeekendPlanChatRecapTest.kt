package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekendPlanChatRecapTest {
    @Test fun chatAndRecap() {
        val fri = LocalDate.of(2027, 3, 12).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "快週末了！有什麼計畫嗎？🗓️"
        assertTrue(line in ChatQuickLines.forFriend(null, fri, 12))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 12))
        assertTrue(WeeklyRecap.message(3, 0, 0, weekendPlans = 2).contains("跟好友聊週末計畫 2 次 🗓️"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("週末計畫"))
    }
}
