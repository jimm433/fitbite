package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TidyUpChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "週末整理完，心情也清爽了嗎？🧹"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 10))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 10))
        assertTrue(WeeklyRecap.message(3, 0, 0, tidyUps = 2).contains("揪好友整理一下 2 次 🧹"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("整理"))
    }
}
