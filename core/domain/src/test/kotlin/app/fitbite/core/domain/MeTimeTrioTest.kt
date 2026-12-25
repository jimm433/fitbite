package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MeTimeTrioTest {
    @Test fun combo() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(hobbiesSent = 1, restDaysSent = 1, songsSent = 3)).first { it.id == "me_time_trio" }.unlocked)
        val b = Achievements.evaluate(base.copy(hobbiesReceived = 1, songsReceived = 2)).first { it.id == "me_time_recv_trio" }
        assertEquals(2, b.current)
        assertFalse(b.unlocked)
    }
}
