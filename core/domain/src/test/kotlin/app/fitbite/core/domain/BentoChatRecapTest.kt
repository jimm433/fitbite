package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BentoChatRecapTest {
    @Test fun chatAndRecap() {
        val sun = LocalDate.of(2027, 3, 7).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val line = "明天要不要一起帶便當？🍱"
        assertTrue(line in ChatQuickLines.forFriend(null, sun, 20))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 20))
        assertFalse(line in ChatQuickLines.forFriend(null, sun, 10))
        assertTrue(WeeklyRecap.message(3, 0, 0, bentos = 2).contains("約好友帶便當 2 次 🍱"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("便當"))
    }
}
