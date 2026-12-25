package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayKinds40Test {
    @Test fun forty() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(holidayKindsSent = 40)).first { it.id == "holiday_kinds_40" }.unlocked)
        assertFalse(Achievements.evaluate(base.copy(holidayKindsSent = 39)).first { it.id == "holiday_kinds_40" }.unlocked)
    }
}
