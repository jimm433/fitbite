package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayKinds30Test {
    @Test fun thirty() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertFalse(Achievements.evaluate(base.copy(holidayKindsSent = 29)).first { it.id == "holiday_kinds_30" }.unlocked)
        assertTrue(Achievements.evaluate(base.copy(holidayKindsSent = 30)).first { it.id == "holiday_kinds_30" }.unlocked)
    }
}
