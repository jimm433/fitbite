package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThanksRecvBadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, thanksReceived = n),
    ).first { it.id == "thanks_recv_10" }

    @Test fun unlocksAtTen() {
        assertFalse(badge(9).unlocked)
        assertTrue(badge(10).unlocked)
    }
}
