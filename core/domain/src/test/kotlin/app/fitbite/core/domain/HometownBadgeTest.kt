package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HometownBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(hometownsSent = 5)).first { it.id == "hometown_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(hometownsReceived = 2)).first { it.id == "hometown_recv_5" }.current)
        assertEquals("🏡 今天有 2 位好友跟你聊家鄉味", CareHint.hometownLine(2))
        assertNull(CareHint.hometownLine(0))
        assertEquals("📨 對方最近跟你聊家鄉味 2 次 🏡", FriendMemories.hometownsReceived(listOf(FriendInteraction.HOMETOWN, FriendInteraction.HOMETOWN)))
        assertNull(FriendMemories.hometownsReceived(listOf(FriendInteraction.HOMETOWN)))
    }
}
