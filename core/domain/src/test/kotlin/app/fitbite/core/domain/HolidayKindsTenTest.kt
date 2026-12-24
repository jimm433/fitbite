package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayKindsTenTest {
    private fun stats(k: Int) = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, holidayKindsSent = k)

    @Test fun tenHolidays() {
        assertTrue(Achievements.evaluate(stats(10)).first { it.id == "holiday_kinds_10" }.unlocked)
        assertFalse(Achievements.evaluate(stats(9)).first { it.id == "holiday_kinds_10" }.unlocked)
    }
}
