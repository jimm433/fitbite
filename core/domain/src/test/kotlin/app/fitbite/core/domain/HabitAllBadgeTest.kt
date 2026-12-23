package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitAllBadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, habitKindsSent = n),
    ).first { it.id == "habit_all" }

    @Test fun unlocksWithAllSix() {
        assertFalse(badge(5).unlocked)
        assertTrue(badge(6).unlocked)
    }
}
