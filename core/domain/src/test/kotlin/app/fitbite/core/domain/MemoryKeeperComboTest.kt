package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryKeeperComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(photosSent = 1, sceneriesSent = 2, journalsSent = 1)).first { it.id == "memory_keeper_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(photosReceived = 1, journalsReceived = 1)).first { it.id == "memory_keeper_recv_trio" }.current)
    }
}
