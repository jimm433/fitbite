package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WellDoneExtrasTest {
    @Test fun badgesLinesMemory() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, wellDonesSent = 5, wellDonesReceived = 5),
        )
        assertTrue(b.first { it.id == "well_done_5" }.unlocked)
        assertTrue(b.first { it.id == "well_done_recv_5" }.unlocked)
        assertEquals("🍵 今天有 2 位好友說你辛苦了", CareHint.wellDoneLine(2))
        assertEquals("📨 對方最近跟你說辛苦了 2 次 🍵", FriendMemories.wellDonesReceived(List(2) { FriendInteraction.WELL_DONE }))
    }
}
