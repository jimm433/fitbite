package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuietTimeComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(readPagesSent = 1, journalsSent = 2, phoneDownsSent = 1)).first { it.id == "quiet_time_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(readPagesReceived = 1, phoneDownsReceived = 1)).first { it.id == "quiet_time_recv_trio" }.current)
    }
}
