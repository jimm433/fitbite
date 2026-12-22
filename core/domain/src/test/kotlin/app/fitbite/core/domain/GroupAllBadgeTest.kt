package app.fitbite.core.domain

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class GroupAllBadgeTest {
    private fun stats(n: Int) = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, groupAllDays = n)

    @Test fun unlocks_after_one_day() {
        assertFalse(Achievements.evaluate(stats(0)).first { it.id == "group_all_1" }.unlocked)
        assertTrue(Achievements.evaluate(stats(1)).first { it.id == "group_all_1" }.unlocked)
    }
}
