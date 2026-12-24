package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CookChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        assertTrue("週末要不要自己煮點什麼？🍳" in ChatQuickLines.forFriend(null, sat, 15))
        assertFalse("週末要不要自己煮點什麼？🍳" in ChatQuickLines.forFriend(null, wed, 15))
        assertTrue(WeeklyRecap.message(3, 0, 0, cooks = 2).contains("揪好友一起下廚 2 次 🍳"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("下廚"))
    }
}
