package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(dreamsSent = 5)).first { it.id == "dream_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(dreamsReceived = 2)).first { it.id == "dream_recv_5" }.current)
        assertEquals("🌠 今天有 2 位好友跟你聊小夢想", CareHint.dreamLine(2))
        assertNull(CareHint.dreamLine(0))
        assertEquals("📨 對方最近跟你聊小夢想 2 次 🌠", FriendMemories.dreamsReceived(listOf(FriendInteraction.DREAM, FriendInteraction.DREAM)))
        assertNull(FriendMemories.dreamsReceived(listOf(FriendInteraction.DREAM)))
    }
}
