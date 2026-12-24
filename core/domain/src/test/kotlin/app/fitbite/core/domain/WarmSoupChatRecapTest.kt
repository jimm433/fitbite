package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WarmSoupChatRecapTest {
    @Test fun chatAndRecap() {
        val jan = LocalDate.of(2027, 1, 6).toEpochDay()
        val july = LocalDate.of(2027, 7, 3).toEpochDay()
        assertTrue("天冷了，晚餐喝碗熱湯吧 🍲" in ChatQuickLines.forFriend(null, jan, 18))
        assertFalse("天冷了，晚餐喝碗熱湯吧 🍲" in ChatQuickLines.forFriend(null, july, 18))
        assertTrue(WeeklyRecap.message(3, 0, 0, warmSoups = 2).contains("提醒好友喝熱湯 2 次 🍲"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("熱湯"))
    }
}
