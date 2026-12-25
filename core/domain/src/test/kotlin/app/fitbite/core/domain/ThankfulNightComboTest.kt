package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThankfulNightComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(gratefulsSent = 1, goodThingsSent = 2, journalsSent = 1)).first { it.id == "thankful_night_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(gratefulsReceived = 1, journalsReceived = 1)).first { it.id == "thankful_night_recv_trio" }.current)
    }
}
