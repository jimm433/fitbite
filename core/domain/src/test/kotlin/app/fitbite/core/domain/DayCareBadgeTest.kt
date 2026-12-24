package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayCareBadgeTest {
    private fun badge(luck: Int, done: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, goodLucksSent = luck, wellDonesSent = done),
    ).first { it.id == "day_care_20" }

    @Test fun combined() {
        assertTrue(badge(12, 8).unlocked)
        assertFalse(badge(12, 7).unlocked)
    }
}
