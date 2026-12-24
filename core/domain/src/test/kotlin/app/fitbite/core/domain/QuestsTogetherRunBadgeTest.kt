package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestsTogetherRunBadgeTest {
    private fun badge(run: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, questsTogetherBestRun = run),
    ).first { it.id == "quests_together_run_7" }

    @Test fun unlocksAtSeven() {
        assertFalse(badge(6).unlocked)
        assertTrue(badge(Achievements.longestRun((10L..16L).toSet())).unlocked)
    }
}
