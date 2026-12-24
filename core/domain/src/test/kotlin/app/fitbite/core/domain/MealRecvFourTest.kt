package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MealRecvFourTest {
    private fun stats(a: Int, b: Int, c: Int, d: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        brunchesReceived = a, picnicsReceived = b, slowEatsReceived = c, veggiesReceived = d,
    )

    @Test fun allFourKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 1, 2)).first { it.id == "meal_recv_four" }.unlocked)
        val two = Achievements.evaluate(stats(0, 1, 0, 3)).first { it.id == "meal_recv_four" }
        assertFalse(two.unlocked)
        assertEquals(2, two.current)
    }
}
