package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorfulDaysComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(colorTalksSent = 1, sceneriesSent = 2, sunsetsSent = 1)).first { it.id == "colorful_days_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(colorTalksReceived = 1, sunsetsReceived = 1)).first { it.id == "colorful_days_recv_trio" }.current)
    }
}
