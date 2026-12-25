package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KindnessComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(kindActsSent = 1, smilesSent = 2, thinkingOfYouSent = 1)).first { it.id == "kindness_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(kindActsReceived = 1, thinkingOfYouReceived = 1)).first { it.id == "kindness_recv_trio" }.current)
    }
}
