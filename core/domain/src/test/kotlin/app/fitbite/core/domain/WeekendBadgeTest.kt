package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekendBadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, weekendWishesSent = n),
    ).first { it.id == "weekend_5" }

    @Test fun unlocksAtFive() {
        assertFalse(badge(4).unlocked)
        assertTrue(badge(5).unlocked)
    }
}
