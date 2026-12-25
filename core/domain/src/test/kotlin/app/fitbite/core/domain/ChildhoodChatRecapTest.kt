package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChildhoodChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "小時候最喜歡玩什麼呢？🪁"
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 20))
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 20))
        assertTrue(WeeklyRecap.message(3, 0, 0, childhoods = 2).contains("跟好友聊小時候 2 次 🪁"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("聊小時候"))
    }
}
