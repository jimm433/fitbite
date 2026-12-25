package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeResetTrioTest {
    @Test fun combo() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(tidyUpsSent = 1, cooksSent = 1, mealPrepsSent = 3)).first { it.id == "home_reset_trio" }.unlocked)
        val b = Achievements.evaluate(base.copy(tidyUpsReceived = 1, cooksReceived = 2)).first { it.id == "home_reset_recv_trio" }
        assertEquals(2, b.current)
        assertFalse(b.unlocked)
    }
}
