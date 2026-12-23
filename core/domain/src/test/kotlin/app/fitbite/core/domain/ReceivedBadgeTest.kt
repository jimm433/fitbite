package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceivedBadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, received = n),
    ).first { it.id == "received_30" }

    @Test fun unlocksAtThirty() {
        assertFalse(badge(29).unlocked)
        assertTrue(badge(30).unlocked)
    }
}
