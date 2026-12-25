package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PraiseBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(praisesSent = 5)).first { it.id == "praise_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(praisesReceived = 2)).first { it.id == "praise_recv_5" }.current)
        assertEquals("🌟 今天有 2 位好友誇你很棒", CareHint.praiseLine(2))
        assertNull(CareHint.praiseLine(0))
        assertEquals("📨 對方最近誇你很棒 2 次 🌟", FriendMemories.praisesReceived(listOf(FriendInteraction.PRAISE, FriendInteraction.PRAISE)))
        assertNull(FriendMemories.praisesReceived(listOf(FriendInteraction.PRAISE)))
    }
}
