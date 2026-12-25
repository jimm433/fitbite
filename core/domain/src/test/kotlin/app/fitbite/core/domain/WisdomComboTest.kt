package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WisdomComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(lifeTipsSent = 1, learnNewSent = 2, tidyUpsSent = 1)).first { it.id == "wisdom_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(lifeTipsReceived = 1, tidyUpsReceived = 1)).first { it.id == "wisdom_recv_trio" }.current)
    }
}
