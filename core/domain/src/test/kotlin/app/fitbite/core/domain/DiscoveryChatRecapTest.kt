package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "最近有什麼有趣的小發現嗎？🔍"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 14))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 14))
        assertTrue(WeeklyRecap.message(3, 0, 0, discoveries = 2).contains("跟好友分享小發現 2 次 🔍"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("小發現"))
    }
}
