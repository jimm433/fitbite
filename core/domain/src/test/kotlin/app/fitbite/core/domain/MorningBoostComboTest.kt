package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorningBoostComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(waterBottlesSent = 1, lookForwardsSent = 2, goodLucksSent = 1)).first { it.id == "morning_boost_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(lookForwardsReceived = 1, goodLucksReceived = 1)).first { it.id == "morning_boost_recv_trio" }.current)
    }
}
