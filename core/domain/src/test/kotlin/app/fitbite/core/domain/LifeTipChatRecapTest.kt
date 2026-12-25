package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeTipChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "最近有學到什麼好用的生活小撇步嗎？🪄"
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 12))
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 12))
        assertTrue(WeeklyRecap.message(3, 0, 0, lifeTips = 2).contains("跟好友交換生活小撇步 2 次 🪄"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("小撇步"))
    }
}
