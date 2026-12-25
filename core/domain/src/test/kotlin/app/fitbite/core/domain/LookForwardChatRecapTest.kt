package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LookForwardChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val line = "早安！今天有什麼期待的事嗎？🌈"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 7))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 7))
        assertTrue(WeeklyRecap.message(3, 0, 0, lookForwards = 2).contains("跟好友分享期待的事 2 次 🌈"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("期待的事"))
    }
}
