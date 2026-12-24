package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestDayChatRecapTest {
    @Test fun chatAndRecap() {
        val sun = LocalDate.of(2027, 3, 7).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val line = "週日了，今天就慢慢來、好好放鬆吧 🛋️"
        assertTrue(line in ChatQuickLines.forFriend(null, sun, 10))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 10))
        assertFalse(line in ChatQuickLines.forFriend(null, sun, 16))
        assertTrue(WeeklyRecap.message(3, 0, 0, restDays = 2).contains("提醒好友好好放鬆 2 次 🛋️"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("放鬆"))
    }
}
