package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekendHeartTest {
    @Test fun combo() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        val sent = base.copy(familyCallsSent = 1, restDaysSent = 2, brunchesSent = 1, groceriesSent = 1)
        assertTrue(Achievements.evaluate(sent).first { it.id == "weekend_heart_four" }.unlocked)
        val b = Achievements.evaluate(base.copy(familyCallsReceived = 1)).first { it.id == "weekend_heart_recv_four" }
        assertEquals(1, b.current)
        assertFalse(b.unlocked)
    }
}
