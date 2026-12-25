package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrowthComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(learnNewSent = 1, readPagesSent = 2, hobbiesSent = 1)).first { it.id == "growth_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(learnNewReceived = 1, hobbiesReceived = 1)).first { it.id == "growth_recv_trio" }.current)
    }
}
