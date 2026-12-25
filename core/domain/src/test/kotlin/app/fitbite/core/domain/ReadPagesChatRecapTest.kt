package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadPagesChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "最近在讀什麼書嗎？📖"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 14))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 14))
        assertTrue(WeeklyRecap.message(3, 0, 0, readPages = 2).contains("揪好友讀書 2 次 📖"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("讀書"))
    }
}
