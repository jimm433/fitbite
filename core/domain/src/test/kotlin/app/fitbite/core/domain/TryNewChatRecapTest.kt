package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TryNewChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val thu = LocalDate.of(2027, 3, 11).toEpochDay()
        assertTrue("今天有想試的新菜色嗎？🥗" in ChatQuickLines.forFriend(null, wed, 17))
        assertFalse("今天有想試的新菜色嗎？🥗" in ChatQuickLines.forFriend(null, thu, 17))
        assertTrue(WeeklyRecap.message(3, 0, 0, tryNew = 1).contains("揪好友試新菜色 1 次 🥗"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("新菜色"))
    }
}
