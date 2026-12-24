package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonsRecvTrioTest {
    private fun stats(w: Int, c: Int, s: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        warmUpsReceived = w, coolDownsReceived = c, warmSoupsReceived = s,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 1)).first { it.id == "seasons_recv_trio" }.unlocked)
        val two = Achievements.evaluate(stats(3, 0, 1)).first { it.id == "seasons_recv_trio" }
        assertFalse(two.unlocked)
        assertEquals(2, two.current)
    }
}
