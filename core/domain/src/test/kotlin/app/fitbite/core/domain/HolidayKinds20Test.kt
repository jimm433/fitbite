package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayKinds20Test {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, holidayKindsSent = n),
    ).first { it.id == "holiday_kinds_20" }

    @Test fun twentyKinds() {
        assertTrue(badge(20).unlocked)
        assertFalse(badge(19).unlocked)
    }
}
