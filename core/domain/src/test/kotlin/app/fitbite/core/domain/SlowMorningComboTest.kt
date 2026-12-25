package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlowMorningComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(breakfastTalksSent = 1, brunchesSent = 2, lookForwardsSent = 1)).first { it.id == "slow_morning_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(breakfastTalksReceived = 1, lookForwardsReceived = 1)).first { it.id == "slow_morning_recv_trio" }.current)
    }
}
