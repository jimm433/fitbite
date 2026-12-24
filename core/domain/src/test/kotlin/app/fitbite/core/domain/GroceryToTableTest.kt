package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GroceryToTableTest {
    private fun stats(g: Int, m: Int, c: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        groceriesSent = g, mealPrepsSent = m, cooksSent = c,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 2)).first { it.id == "grocery_to_table" }.unlocked)
        val two = Achievements.evaluate(stats(2, 0, 1)).first { it.id == "grocery_to_table" }
        assertFalse(two.unlocked)
        assertEquals(2, two.current)
    }
}
