package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FourSeasonsComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(seasonsSent = 1, sunsetsSent = 2, sceneriesSent = 1)).first { it.id == "four_seasons_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(seasonsReceived = 1, sceneriesReceived = 1)).first { it.id == "four_seasons_recv_trio" }.current)
    }
}
