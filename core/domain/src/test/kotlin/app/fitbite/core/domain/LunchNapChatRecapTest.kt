package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LunchNapChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val line = "吃飽記得閉眼休息一下 😴"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 13))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 13))
        assertTrue(WeeklyRecap.message(3, 0, 0, lunchNaps = 2).contains("揪好友午休 2 次 😴"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("午休"))
    }
}
