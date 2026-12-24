package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayRecvFifteenTest {
    @Test fun fifteenKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        val b = Achievements.evaluate(base.copy(holidayKindsReceived = 12)).first { it.id == "holiday_recv_kinds_15" }
        assertEquals(12, b.current)
        assertFalse(b.unlocked)
        assertTrue(Achievements.evaluate(base.copy(holidayKindsReceived = 15)).first { it.id == "holiday_recv_kinds_15" }.unlocked)
    }
}
