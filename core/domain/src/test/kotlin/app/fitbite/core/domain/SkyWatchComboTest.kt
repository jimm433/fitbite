package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyWatchComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(weatherTalksSent = 1, seasonsSent = 2, sunshinesSent = 1)).first { it.id == "sky_watch_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(weatherTalksReceived = 1, sunshinesReceived = 1)).first { it.id == "sky_watch_recv_trio" }.current)
    }
}
