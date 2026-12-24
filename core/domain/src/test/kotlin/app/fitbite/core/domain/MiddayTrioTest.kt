package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MiddayTrioTest {
    @Test fun combo() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(slowEatsSent = 1, lunchNapsSent = 1, teaBreaksSent = 3)).first { it.id == "midday_trio" }.unlocked)
        val b = Achievements.evaluate(base.copy(lunchNapsReceived = 2)).first { it.id == "midday_recv_trio" }
        assertEquals(1, b.current)
        assertFalse(b.unlocked)
    }
}
