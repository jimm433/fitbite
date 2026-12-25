package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnNewChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val line = "今天有學到什麼新東西嗎？💡"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 20))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 20))
        assertTrue(WeeklyRecap.message(3, 0, 0, learnNews = 2).contains("跟好友一起學新東西 2 次 💡"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("學新東西"))
    }
}
