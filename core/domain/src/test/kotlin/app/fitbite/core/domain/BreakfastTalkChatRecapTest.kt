package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BreakfastTalkChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "週末早上最想吃什麼早餐呢？🥐"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 8))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 8))
        assertTrue(WeeklyRecap.message(3, 0, 0, breakfastTalks = 2).contains("跟好友聊喜歡的早餐 2 次 🥐"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("聊喜歡的早餐"))
    }
}
