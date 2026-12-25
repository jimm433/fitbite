package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CozyAfternoonComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(comfortItemsSent = 1, teaBreaksSent = 2, praisesSent = 1)).first { it.id == "cozy_afternoon_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(comfortItemsReceived = 1, praisesReceived = 1)).first { it.id == "cozy_afternoon_recv_trio" }.current)
    }
}
