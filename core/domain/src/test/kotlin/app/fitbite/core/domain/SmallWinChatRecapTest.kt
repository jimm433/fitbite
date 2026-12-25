package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmallWinChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "這週有什麼小小的進步想分享嗎？👣"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 19))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 19))
        assertTrue(WeeklyRecap.message(3, 0, 0, smallWins = 2).contains("跟好友分享小進步 2 次 👣"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("小進步"))
    }
}
