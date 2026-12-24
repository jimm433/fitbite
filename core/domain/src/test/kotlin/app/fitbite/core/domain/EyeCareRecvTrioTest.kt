package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EyeCareRecvTrioTest {
    private fun stats(e: Int, p: Int, s: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        eyeRestsReceived = e, phoneDownsReceived = p, sunshinesReceived = s,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 2, 1)).first { it.id == "eye_care_recv_trio" }.unlocked)
        val one = Achievements.evaluate(stats(4, 0, 0)).first { it.id == "eye_care_recv_trio" }
        assertFalse(one.unlocked)
        assertEquals(1, one.current)
    }
}
