package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MealBadgesTest {
    private fun badges(days: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, threeMealDays = days),
    ).associateBy { it.id }

    @Test
    fun unlocksAtSevenAndThirty() {
        assertFalse(badges(6).getValue("meals_7").unlocked)
        assertTrue(badges(7).getValue("meals_7").unlocked)
        assertFalse(badges(29).getValue("meals_30").unlocked)
        assertTrue(badges(30).getValue("meals_30").unlocked)
    }
}
