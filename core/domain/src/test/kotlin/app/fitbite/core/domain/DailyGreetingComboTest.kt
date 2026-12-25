package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyGreetingComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(smilesSent = 1, thinkingOfYouSent = 2, goodLucksSent = 1)).first { it.id == "daily_greeting_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(smilesReceived = 1, goodLucksReceived = 1)).first { it.id == "daily_greeting_recv_trio" }.current)
    }
}
