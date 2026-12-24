package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StairsExtrasTest {
    @Test fun badgesLineMemory() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, stairsSent = 5, stairsReceived = 5),
        )
        assertTrue(b.first { it.id == "stairs_5" }.unlocked)
        assertTrue(b.first { it.id == "stairs_recv_5" }.unlocked)
        assertEquals("🪜 今天有 2 位好友揪你走樓梯", CareHint.stairsLine(2))
        assertEquals("📨 對方最近揪你走樓梯 3 次 🪜", FriendMemories.stairsReceived(List(3) { FriendInteraction.STAIRS }))
    }
}
