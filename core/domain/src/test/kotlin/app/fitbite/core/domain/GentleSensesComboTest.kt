package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GentleSensesComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(scentTalksSent = 1, freshAirsSent = 2, plantCaresSent = 1)).first { it.id == "gentle_senses_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(scentTalksReceived = 1, plantCaresReceived = 1)).first { it.id == "gentle_senses_recv_trio" }.current)
    }
}
