package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OutdoorComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(sceneriesSent = 1, picnicsSent = 2, sunshinesSent = 1)).first { it.id == "outdoor_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(sceneriesReceived = 1, sunshinesReceived = 1)).first { it.id == "outdoor_recv_trio" }.current)
    }
}
