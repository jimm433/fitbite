package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveFiveTest {
    private fun stats(w: Int, e: Int, s: Int, st: Int, sun: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        walkInvitesSent = w, eveningWalksSent = e, stretchInvitesSent = s, stairsSent = st, sunshinesSent = sun,
    )

    @Test fun allFiveKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 1, 1, 1)).first { it.id == "move_five" }.unlocked)
        val four = Achievements.evaluate(stats(2, 1, 1, 0, 3)).first { it.id == "move_five" }
        assertFalse(four.unlocked)
        assertEquals(4, four.current)
    }
}
