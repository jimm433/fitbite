package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneryChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "週末有出門走走嗎？看到什麼好風景？🏞️"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 15))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 15))
        assertTrue(WeeklyRecap.message(3, 0, 0, sceneries = 2).contains("跟好友分享風景 2 次 🏞️"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("風景"))
    }
}
