package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayRecvKinds25Test {
    @Test fun twentyFive() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        val b = Achievements.evaluate(base.copy(holidayKindsReceived = 24)).first { it.id == "holiday_recv_kinds_25" }
        assertEquals(24, b.current)
        assertFalse(b.unlocked)
        assertTrue(Achievements.evaluate(base.copy(holidayKindsReceived = 25)).first { it.id == "holiday_recv_kinds_25" }.unlocked)
    }
}
