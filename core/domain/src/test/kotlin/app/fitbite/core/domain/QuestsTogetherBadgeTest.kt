package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestsTogetherBadgeTest {
    private fun badge(days: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, questsTogetherDays = days),
    ).first { it.id == "quests_together_5" }

    @Test fun fiveDays() {
        assertTrue(badge(5).unlocked)
        assertFalse(badge(4).unlocked)
    }
}
