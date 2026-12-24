package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CheerSentTrioTest {
    private fun stats(g: Int, w: Int, n: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        goodLucksSent = g, wellDonesSent = w, newWeeksSent = n,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 3, 1)).first { it.id == "cheer_sent_trio" }.unlocked)
        val two = Achievements.evaluate(stats(1, 0, 2)).first { it.id == "cheer_sent_trio" }
        assertFalse(two.unlocked)
        assertEquals(2, two.current)
    }
}
