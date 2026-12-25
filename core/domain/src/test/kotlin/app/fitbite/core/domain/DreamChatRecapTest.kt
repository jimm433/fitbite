package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "最近有什麼想做的小事嗎？說來聽聽 🌠"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 21))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 21))
        assertTrue(WeeklyRecap.message(3, 0, 0, dreams = 2).contains("跟好友聊小夢想 2 次 🌠"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("夢想"))
    }
}
