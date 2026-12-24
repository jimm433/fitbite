package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EveningWalkExtrasTest {
    @Test fun badgesLineMemory() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, eveningWalksSent = 5, eveningWalksReceived = 5),
        )
        assertTrue(b.first { it.id == "evening_walk_5" }.unlocked)
        assertTrue(b.first { it.id == "evening_walk_recv_5" }.unlocked)
        assertEquals("🌙 今天有 2 位好友揪你飯後散步", CareHint.eveningWalkLine(2))
        assertEquals("📨 對方最近揪你飯後散步 2 次 🌙", FriendMemories.eveningWalksReceived(List(2) { FriendInteraction.EVENING_WALK }))
    }
}
