package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayRecvKinds35Test {
    @Test fun thirtyFive() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(holidayKindsReceived = 35)).first { it.id == "holiday_recv_kinds_35" }.unlocked)
        assertFalse(Achievements.evaluate(base.copy(holidayKindsReceived = 34)).first { it.id == "holiday_recv_kinds_35" }.unlocked)
    }
}
