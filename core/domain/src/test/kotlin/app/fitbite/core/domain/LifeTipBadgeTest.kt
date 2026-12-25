package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeTipBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(lifeTipsSent = 5)).first { it.id == "life_tip_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(lifeTipsReceived = 2)).first { it.id == "life_tip_recv_5" }.current)
        assertEquals("🪄 今天有 2 位好友跟你分享小撇步", CareHint.lifeTipLine(2))
        assertNull(CareHint.lifeTipLine(0))
        assertEquals("📨 對方最近跟你分享小撇步 2 次 🪄", FriendMemories.lifeTipsReceived(listOf(FriendInteraction.LIFE_TIP, FriendInteraction.LIFE_TIP)))
        assertNull(FriendMemories.lifeTipsReceived(listOf(FriendInteraction.LIFE_TIP)))
    }
}
