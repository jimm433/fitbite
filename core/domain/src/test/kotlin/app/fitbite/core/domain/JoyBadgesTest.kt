package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JoyBadgesTest {
    @Test fun combos() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        val sent = Achievements.evaluate(base.copy(goodThingsSent = 1, happyTooSent = 1, clapsSent = 1, hugsSent = 2))
        assertTrue(sent.first { it.id == "joy_four" }.unlocked)
        val recv = Achievements.evaluate(base.copy(goodThingsReceived = 1, hugsReceived = 1)).first { it.id == "joy_recv_trio" }
        assertEquals(2, recv.current)
        assertFalse(recv.unlocked)
    }
}
