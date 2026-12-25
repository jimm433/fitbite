package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayfulComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(childhoodsSent = 1, puzzlesSent = 2, funniesSent = 1)).first { it.id == "playful_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(childhoodsReceived = 1, funniesReceived = 1)).first { it.id == "playful_recv_trio" }.current)
    }
}
