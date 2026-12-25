package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrainFunComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(puzzlesSent = 1, funniesSent = 2, learnNewSent = 1)).first { it.id == "brain_fun_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(puzzlesReceived = 1, learnNewReceived = 1)).first { it.id == "brain_fun_recv_trio" }.current)
    }
}
