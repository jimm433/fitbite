package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestRecvTrioTest {
    private fun stats(p: Int, b: Int, d: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        phoneDownsReceived = p, bedtimeStretchesReceived = b, breathesReceived = d,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 3)).first { it.id == "rest_recv_trio" }.unlocked)
        val two = Achievements.evaluate(stats(2, 0, 1)).first { it.id == "rest_recv_trio" }
        assertFalse(two.unlocked)
        assertEquals(2, two.current)
    }
}
