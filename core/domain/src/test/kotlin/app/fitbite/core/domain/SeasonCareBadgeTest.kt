package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonCareBadgeTest {
    private fun badge(warm: Int, cool: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, warmUpsSent = warm, coolDownsSent = cool),
    ).first { it.id == "season_care_20" }

    @Test fun sumsBoth() {
        assertTrue(badge(12, 8).unlocked)
        assertFalse(badge(12, 7).unlocked)
    }
}
