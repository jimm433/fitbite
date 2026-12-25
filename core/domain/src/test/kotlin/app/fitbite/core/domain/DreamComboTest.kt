package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(dreamsSent = 1, lookForwardsSent = 2, learnNewSent = 1)).first { it.id == "dream_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(dreamsReceived = 1, learnNewReceived = 1)).first { it.id == "dream_recv_trio" }.current)
    }
}
