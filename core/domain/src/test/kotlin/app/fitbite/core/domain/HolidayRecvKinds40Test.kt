package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayRecvKinds40Test {
    @Test fun thirtyFive() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(holidayKindsReceived = 40)).first { it.id == "holiday_recv_kinds_40" }.unlocked)
        assertFalse(Achievements.evaluate(base.copy(holidayKindsReceived = 39)).first { it.id == "holiday_recv_kinds_40" }.unlocked)
    }
}
