package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplorerComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(placesSent = 1, sceneriesSent = 2, picnicsSent = 1)).first { it.id == "explorer_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(placesReceived = 1, picnicsReceived = 1)).first { it.id == "explorer_recv_trio" }.current)
    }
}
