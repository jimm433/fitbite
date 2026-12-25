package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepByStepComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(smallWinsSent = 1, goodThingsSent = 2, praisesSent = 1)).first { it.id == "step_by_step_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(smallWinsReceived = 1, praisesReceived = 1)).first { it.id == "step_by_step_recv_trio" }.current)
    }
}
