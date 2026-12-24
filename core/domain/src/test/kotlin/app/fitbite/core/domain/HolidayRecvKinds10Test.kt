package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayRecvKinds10Test {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, holidayKindsReceived = n),
    ).first { it.id == "holiday_recv_kinds_10" }

    @Test fun tenKinds() {
        assertTrue(badge(10).unlocked)
        assertFalse(badge(9).unlocked)
    }
}
