package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WarmHeartComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(thinkingOfYouSent = 1, hugsSent = 2, praisesSent = 1)).first { it.id == "warm_heart_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(thinkingOfYouReceived = 1, praisesReceived = 1)).first { it.id == "warm_heart_recv_trio" }.current)
    }
}
