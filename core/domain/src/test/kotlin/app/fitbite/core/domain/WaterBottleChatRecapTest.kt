package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterBottleChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        assertTrue("出門記得帶水壺喔 🫗" in ChatQuickLines.forFriend(null, wed, 7))
        assertFalse("出門記得帶水壺喔 🫗" in ChatQuickLines.forFriend(null, sat, 7))
        assertTrue(WeeklyRecap.message(3, 0, 0, waterBottles = 2).contains("提醒好友帶水壺 2 次 🫗"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("水壺"))
    }
}
