package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HobbyChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "最近有沒有讓你開心的小興趣？🎨"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 19))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 19))
        assertTrue(WeeklyRecap.message(3, 0, 0, hobbies = 2).contains("揪好友做喜歡的事 2 次 🎨"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("喜歡的事"))
    }
}
