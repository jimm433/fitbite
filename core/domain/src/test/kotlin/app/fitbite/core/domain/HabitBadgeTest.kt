package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitBadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, habitInvitesSent = n),
    ).first { it.id == "habit_20" }

    @Test fun unlocksAtTwenty() {
        assertFalse(badge(19).unlocked)
        assertTrue(badge(20).unlocked)
    }
}
