package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CheerRecvTrioTest {
    private fun stats(g: Int, w: Int, n: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        goodLucksReceived = g, wellDonesReceived = w, newWeeksReceived = n,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(2, 1, 1)).first { it.id == "cheer_recv_trio" }.unlocked)
        val one = Achievements.evaluate(stats(0, 0, 4)).first { it.id == "cheer_recv_trio" }
        assertFalse(one.unlocked)
        assertEquals(1, one.current)
    }
}
