package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MorningFreshFourTest {
    @Test fun combo() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(freshAirsSent = 1, waterBottlesSent = 1, warmUpsSent = 1, goodMorningsSent = 2)).first { it.id == "morning_fresh_four" }.unlocked)
        val b = Achievements.evaluate(base.copy(freshAirsReceived = 1, goodLucksReceived = 1, warmUpsReceived = 1)).first { it.id == "morning_fresh_recv_four" }
        assertEquals(3, b.current)
        assertFalse(b.unlocked)
    }
}
