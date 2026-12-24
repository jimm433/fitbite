package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PicnicChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val julySat = LocalDate.of(2027, 7, 3).toEpochDay()
        assertTrue("天氣不錯，要不要一起去野餐？🧺" in ChatQuickLines.forFriend(null, sat, 11))
        assertFalse("天氣不錯，要不要一起去野餐？🧺" in ChatQuickLines.forFriend(null, julySat, 11))
        assertTrue(WeeklyRecap.message(3, 0, 0, picnics = 1).contains("揪好友去野餐 1 次 🧺"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("野餐"))
    }
}
