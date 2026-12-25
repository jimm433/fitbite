package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PraiseChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "今天有沒有一件小事，做得很棒？🌟"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 15))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 15))
        assertTrue(WeeklyRecap.message(3, 0, 0, praises = 2).contains("誇誇好友 2 次 🌟"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("誇誇"))
    }
}
