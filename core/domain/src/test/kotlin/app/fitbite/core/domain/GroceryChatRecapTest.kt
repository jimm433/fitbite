package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GroceryChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val line = "要不要一起去買菜，挑點新鮮蔬果？🛒"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 16))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 16))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 12))
        assertTrue(WeeklyRecap.message(3, 0, 0, groceries = 2).contains("揪好友去買菜 2 次 🛒"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("買菜"))
    }
}
