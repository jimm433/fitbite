package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayRecvKindsTest {
    private fun stats(k: Int) = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, holidayKindsReceived = k)

    @Test fun fiveHolidays() {
        assertTrue(Achievements.evaluate(stats(5)).first { it.id == "holiday_recv_kinds_5" }.unlocked)
        assertFalse(Achievements.evaluate(stats(4)).first { it.id == "holiday_recv_kinds_5" }.unlocked)
    }
}
