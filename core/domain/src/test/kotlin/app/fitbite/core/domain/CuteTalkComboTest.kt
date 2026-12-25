package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CuteTalkComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(animalTalksSent = 1, comfortItemsSent = 2, childhoodsSent = 1)).first { it.id == "cute_talk_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(animalTalksReceived = 1, childhoodsReceived = 1)).first { it.id == "cute_talk_recv_trio" }.current)
    }
}
