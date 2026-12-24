package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlowEatChatRecapTest {
    @Test fun chatAndRecap() {
        val day = LocalDate.of(2027, 3, 10).toEpochDay()
        assertTrue("午餐吃什麼？記得慢慢吃 🐢" in ChatQuickLines.forFriend(null, day, 12))
        assertFalse("午餐吃什麼？記得慢慢吃 🐢" in ChatQuickLines.forFriend(null, day, 16))
        assertTrue(WeeklyRecap.message(3, 0, 0, slowEats = 2).contains("提醒好友慢慢吃 2 次 🐢"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("慢慢吃"))
    }
}
