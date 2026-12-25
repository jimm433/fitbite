package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTasteComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(hometownsSent = 1, recipesSent = 2, familyCallsSent = 1)).first { it.id == "home_taste_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(hometownsReceived = 1, familyCallsReceived = 1)).first { it.id == "home_taste_recv_trio" }.current)
    }
}
