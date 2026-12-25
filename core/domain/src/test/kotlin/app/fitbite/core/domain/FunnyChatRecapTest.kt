package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FunnyChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "今天有什麼讓你笑出來的事嗎？😄"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 20))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 20))
        assertTrue(WeeklyRecap.message(3, 0, 0, funnies = 2).contains("跟好友分享好笑的事 2 次 😄"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("好笑"))
    }
}
