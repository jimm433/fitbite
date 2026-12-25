package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComfortItemChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "最近有什麼讓你覺得療癒的小東西嗎？🧸"
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 16))
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 16))
        assertTrue(WeeklyRecap.message(3, 0, 0, comfortItems = 2).contains("跟好友分享療癒小物 2 次 🧸"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("療癒小物"))
    }
}
