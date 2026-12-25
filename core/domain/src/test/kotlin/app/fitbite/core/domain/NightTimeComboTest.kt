package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NightTimeComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(sunsetsSent = 1, songsSent = 2, stargazesSent = 1)).first { it.id == "night_time_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(sunsetsReceived = 1, stargazesReceived = 1)).first { it.id == "night_time_recv_trio" }.current)
    }
}
