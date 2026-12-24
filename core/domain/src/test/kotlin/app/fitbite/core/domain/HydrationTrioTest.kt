package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HydrationTrioTest {
    private fun stats(w: Int, b: Int, t: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        waterRemindersSent = w, waterBottlesSent = b, teaBreaksSent = t,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 1)).first { it.id == "hydration_trio" }.unlocked)
        val one = Achievements.evaluate(stats(9, 0, 0)).first { it.id == "hydration_trio" }
        assertFalse(one.unlocked)
        assertEquals(1, one.current)
    }
}
