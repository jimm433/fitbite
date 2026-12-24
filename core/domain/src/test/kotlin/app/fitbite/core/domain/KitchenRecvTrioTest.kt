package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KitchenRecvTrioTest {
    private fun stats(m: Int, c: Int, t: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        mealPrepsReceived = m, cooksReceived = c, tryNewReceived = t,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 2, 1)).first { it.id == "kitchen_recv_trio" }.unlocked)
        val one = Achievements.evaluate(stats(0, 4, 0)).first { it.id == "kitchen_recv_trio" }
        assertFalse(one.unlocked)
        assertEquals(1, one.current)
    }
}
