package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GroceryToTableRecvTest {
    private fun stats(g: Int, m: Int, c: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        groceriesReceived = g, mealPrepsReceived = m, cooksReceived = c,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 1)).first { it.id == "grocery_to_table_recv" }.unlocked)
        val one = Achievements.evaluate(stats(0, 3, 0)).first { it.id == "grocery_to_table_recv" }
        assertFalse(one.unlocked)
        assertEquals(1, one.current)
    }
}
