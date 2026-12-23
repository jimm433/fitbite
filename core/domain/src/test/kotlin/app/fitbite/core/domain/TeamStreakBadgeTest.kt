package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamStreakBadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, bestTeamStreak = n),
    ).first { it.id == "team_streak_3" }

    @Test fun unlocksAtThree() {
        assertFalse(badge(2).unlocked)
        assertTrue(badge(3).unlocked)
    }
}
