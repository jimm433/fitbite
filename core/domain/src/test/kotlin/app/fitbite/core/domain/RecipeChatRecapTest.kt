package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "最近有沒有喜歡的簡單料理？🍳"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 11))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 11))
        assertTrue(WeeklyRecap.message(3, 0, 0, recipes = 2).contains("跟好友分享食譜 2 次 🍳"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("食譜"))
    }
}
