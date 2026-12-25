package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HappyShareComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(funniesSent = 1, goodThingsSent = 2, praisesSent = 1)).first { it.id == "happy_share_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(funniesReceived = 1, praisesReceived = 1)).first { it.id == "happy_share_recv_trio" }.current)
    }
}
