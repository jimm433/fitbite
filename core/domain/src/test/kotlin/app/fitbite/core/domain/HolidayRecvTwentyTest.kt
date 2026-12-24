package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayRecvTwentyTest {
    @Test fun twentyKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        val b = Achievements.evaluate(base.copy(holidayKindsReceived = 16)).first { it.id == "holiday_recv_kinds_20" }
        assertEquals(16, b.current)
        assertFalse(b.unlocked)
        assertTrue(Achievements.evaluate(base.copy(holidayKindsReceived = 20)).first { it.id == "holiday_recv_kinds_20" }.unlocked)
    }
}
