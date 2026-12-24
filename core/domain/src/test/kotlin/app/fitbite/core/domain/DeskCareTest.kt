package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeskCareTest {
    @Test fun combos() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(posturesSent = 1, eyeRestsSent = 1, stairsSent = 1, teaBreaksSent = 1))
            .first { it.id == "desk_care_four" }.unlocked)
        val r = Achievements.evaluate(base.copy(posturesReceived = 1, teaBreaksReceived = 2)).first { it.id == "desk_care_recv_four" }
        assertEquals(2, r.current)
        assertFalse(r.unlocked)
    }
}
