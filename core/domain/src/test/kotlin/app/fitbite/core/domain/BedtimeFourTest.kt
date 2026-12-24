package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BedtimeFourTest {
    @Test fun combo() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(journalsSent = 1, phoneDownsSent = 1, bedtimeStretchesSent = 1, goodnightsSent = 2)).first { it.id == "bedtime_four" }.unlocked)
        val b = Achievements.evaluate(base.copy(journalsReceived = 1, breathesReceived = 1, phoneDownsReceived = 1)).first { it.id == "bedtime_recv_four" }
        assertEquals(3, b.current)
        assertFalse(b.unlocked)
    }
}
