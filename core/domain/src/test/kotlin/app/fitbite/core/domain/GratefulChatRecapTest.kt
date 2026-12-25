package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GratefulChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "今天有什麼想感謝的小事嗎？🌻"
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 21))
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 21))
        assertTrue(WeeklyRecap.message(3, 0, 0, gratefuls = 2).contains("跟好友交換感謝的事 2 次 🌻"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("感謝的事"))
    }
}
