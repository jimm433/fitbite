package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekendLifeFourTest {
    @Test fun combo() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(tidyUpsSent = 1, plantCaresSent = 1, hobbiesSent = 1, cooksSent = 2)).first { it.id == "weekend_life_four" }.unlocked)
        val b = Achievements.evaluate(base.copy(tidyUpsReceived = 1, plantCaresReceived = 1, cooksReceived = 1)).first { it.id == "weekend_life_recv_four" }
        assertEquals(3, b.current)
        assertFalse(b.unlocked)
    }
}
