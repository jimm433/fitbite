package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FreshAirBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(freshAirsSent = 5)).first { it.id == "fresh_air_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(freshAirsReceived = 2)).first { it.id == "fresh_air_recv_5" }.current)
        assertEquals("🪟 今天有 2 位好友揪你開窗透透氣", CareHint.freshAirLine(2))
        assertNull(CareHint.freshAirLine(0))
        assertEquals("📨 對方最近揪你開窗透透氣 2 次 🪟", FriendMemories.freshAirsReceived(listOf(FriendInteraction.FRESH_AIR, FriendInteraction.FRESH_AIR)))
        assertNull(FriendMemories.freshAirsReceived(listOf(FriendInteraction.FRESH_AIR)))
    }
}
