package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostureChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val line = "記得坐正、放鬆一下肩膀喔 🪑"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 9))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 9))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 15))
        assertTrue(WeeklyRecap.message(3, 0, 0, postures = 2).contains("提醒好友坐正 2 次 🪑"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("坐正"))
    }
}
