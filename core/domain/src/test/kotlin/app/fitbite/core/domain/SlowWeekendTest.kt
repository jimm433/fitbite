package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlowWeekendTest {
    @Test fun combos() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        val sent = Achievements.evaluate(base.copy(brunchesSent = 1, groceriesSent = 2, restDaysSent = 1))
        assertTrue(sent.first { it.id == "slow_weekend" }.unlocked)
        val recv = Achievements.evaluate(base.copy(brunchesReceived = 1, restDaysReceived = 1))
        val b = recv.first { it.id == "slow_weekend_recv" }
        assertEquals(2, b.current)
        assertFalse(b.unlocked)
    }
}
