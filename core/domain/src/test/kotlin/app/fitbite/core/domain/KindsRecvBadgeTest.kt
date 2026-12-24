package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KindsRecvBadgeTest {
    private fun stats(k: Int) = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, interactionKindsReceived = k)

    @Test fun tenKinds() {
        assertTrue(Achievements.evaluate(stats(10)).first { it.id == "kinds_recv_10" }.unlocked)
        assertFalse(Achievements.evaluate(stats(9)).first { it.id == "kinds_recv_10" }.unlocked)
    }
}
