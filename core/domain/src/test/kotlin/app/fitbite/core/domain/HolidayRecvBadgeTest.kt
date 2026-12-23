package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayRecvBadgeTest {
    private fun badges(recv: Int, kinds: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, holidayWishesReceived = recv, holidayKindsSent = kinds),
    )

    @Test fun thresholds() {
        assertTrue(badges(5, 4).first { it.id == "holiday_recv_5" }.unlocked)
        assertTrue(badges(5, 4).first { it.id == "holiday_kinds_4" }.unlocked)
        assertFalse(badges(4, 3).first { it.id == "holiday_recv_5" }.unlocked)
        assertFalse(badges(4, 3).first { it.id == "holiday_kinds_4" }.unlocked)
    }
}
