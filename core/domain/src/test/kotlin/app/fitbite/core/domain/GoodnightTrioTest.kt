package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoodnightTrioTest {
    private fun stats(g: Int, p: Int, b: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        goodnightsSent = g, phoneDownsSent = p, bedtimeStretchesSent = b,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 1)).first { it.id == "goodnight_trio" }.unlocked)
        val two = Achievements.evaluate(stats(5, 0, 2)).first { it.id == "goodnight_trio" }
        assertFalse(two.unlocked)
        assertEquals(2, two.current)
    }
}
