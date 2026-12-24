package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayKindsTwentyFiveTest {
    @Test fun twentyFiveKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        val b = Achievements.evaluate(base.copy(holidayKindsSent = 21)).first { it.id == "holiday_kinds_25" }
        assertEquals(21, b.current)
        assertFalse(b.unlocked)
        assertTrue(Achievements.evaluate(base.copy(holidayKindsSent = 25)).first { it.id == "holiday_kinds_25" }.unlocked)
    }
}
