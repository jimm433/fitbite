package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KitchenTrioTest {
    private fun stats(p: Int, c: Int, t: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        mealPrepsSent = p, cooksSent = c, tryNewSent = t,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 1)).first { it.id == "kitchen_trio" }.unlocked)
        val two = Achievements.evaluate(stats(1, 3, 0)).first { it.id == "kitchen_trio" }
        assertFalse(two.unlocked)
        assertEquals(2, two.current)
    }
}
