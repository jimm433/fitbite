package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(discoveriesSent = 5)).first { it.id == "discovery_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(discoveriesReceived = 2)).first { it.id == "discovery_recv_5" }.current)
        assertEquals("🔍 今天有 2 位好友跟你分享小發現", CareHint.discoveryLine(2))
        assertNull(CareHint.discoveryLine(0))
        assertEquals("📨 對方最近跟你分享小發現 2 次 🔍", FriendMemories.discoveriesReceived(listOf(FriendInteraction.DISCOVERY, FriendInteraction.DISCOVERY)))
        assertNull(FriendMemories.discoveriesReceived(listOf(FriendInteraction.DISCOVERY)))
    }
}
