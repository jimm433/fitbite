package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StargazeBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(stargazesSent = 5)).first { it.id == "stargaze_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(stargazesReceived = 2)).first { it.id == "stargaze_recv_5" }.current)
        assertEquals("🌙 今天有 2 位好友揪你看看星星", CareHint.stargazeLine(2))
        assertNull(CareHint.stargazeLine(0))
        assertEquals("📨 對方最近揪你看看星星 2 次 🌙", FriendMemories.stargazesReceived(listOf(FriendInteraction.STARGAZE, FriendInteraction.STARGAZE)))
        assertNull(FriendMemories.stargazesReceived(listOf(FriendInteraction.STARGAZE)))
    }
}
