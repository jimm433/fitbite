package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MealSentFourTest {
    private fun stats(a: Int, b: Int, c: Int, d: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        brunchesSent = a, picnicsSent = b, slowEatsSent = c, veggiesSent = d,
    )

    @Test fun allFourKinds() {
        assertTrue(Achievements.evaluate(stats(1, 2, 1, 1)).first { it.id == "meal_sent_four" }.unlocked)
        val three = Achievements.evaluate(stats(1, 0, 1, 1)).first { it.id == "meal_sent_four" }
        assertFalse(three.unlocked)
        assertEquals(3, three.current)
    }
}
