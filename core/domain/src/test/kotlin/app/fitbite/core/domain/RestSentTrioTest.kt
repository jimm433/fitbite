package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestSentTrioTest {
    private fun stats(p: Int, b: Int, d: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        phoneDownsSent = p, bedtimeStretchesSent = b, breathesSent = d,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 1)).first { it.id == "rest_sent_trio" }.unlocked)
        val two = Achievements.evaluate(stats(0, 2, 1)).first { it.id == "rest_sent_trio" }
        assertFalse(two.unlocked)
        assertEquals(2, two.current)
    }
}
