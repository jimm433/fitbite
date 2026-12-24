package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EveningFourTest {
    @Test fun combo() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        val sent = base.copy(goodThingsSent = 1, songsSent = 1, eveningWalksSent = 1, goodnightsSent = 1)
        assertTrue(Achievements.evaluate(sent).first { it.id == "evening_four" }.unlocked)
        val recv = base.copy(goodThingsReceived = 1, songsReceived = 2)
        val b = Achievements.evaluate(recv).first { it.id == "evening_recv_four" }
        assertEquals(2, b.current)
        assertFalse(b.unlocked)
    }
}
