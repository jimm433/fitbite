package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecvBadges2Test {
    private fun eval(b: Int, p: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, breathesReceived = b, phoneDownsReceived = p),
    )

    @Test fun thresholds() {
        assertFalse(eval(2, 4).first { it.id == "breathe_recv_3" }.unlocked)
        assertTrue(eval(3, 4).first { it.id == "breathe_recv_3" }.unlocked)
        assertFalse(eval(0, 4).first { it.id == "phone_down_recv_5" }.unlocked)
        assertTrue(eval(0, 5).first { it.id == "phone_down_recv_5" }.unlocked)
    }
}
