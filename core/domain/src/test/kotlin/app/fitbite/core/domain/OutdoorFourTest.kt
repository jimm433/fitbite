package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OutdoorFourTest {
    @Test fun combo() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(sunshinesSent = 1, sunsetsSent = 1, eveningWalksSent = 1, picnicsSent = 1)).first { it.id == "outdoor_four" }.unlocked)
        val b = Achievements.evaluate(base.copy(sunsetsReceived = 1, picnicsReceived = 1)).first { it.id == "outdoor_recv_four" }
        assertEquals(2, b.current)
        assertFalse(b.unlocked)
    }
}
