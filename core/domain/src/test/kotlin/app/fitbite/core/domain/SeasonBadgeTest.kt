package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(seasonsSent = 5)).first { it.id == "season_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(seasonsReceived = 2)).first { it.id == "season_recv_5" }.current)
        assertEquals("🍂 今天有 2 位好友跟你聊喜歡的季節", CareHint.seasonLine(2))
        assertNull(CareHint.seasonLine(0))
        assertEquals("📨 對方最近跟你聊喜歡的季節 2 次 🍂", FriendMemories.seasonsReceived(listOf(FriendInteraction.SEASON, FriendInteraction.SEASON)))
        assertNull(FriendMemories.seasonsReceived(listOf(FriendInteraction.SEASON)))
    }
}
