package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChildhoodBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(childhoodsSent = 5)).first { it.id == "childhood_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(childhoodsReceived = 2)).first { it.id == "childhood_recv_5" }.current)
        assertEquals("🪁 今天有 2 位好友跟你聊小時候", CareHint.childhoodLine(2))
        assertNull(CareHint.childhoodLine(0))
        assertEquals("📨 對方最近跟你聊小時候 2 次 🪁", FriendMemories.childhoodsReceived(listOf(FriendInteraction.CHILDHOOD, FriendInteraction.CHILDHOOD)))
        assertNull(FriendMemories.childhoodsReceived(listOf(FriendInteraction.CHILDHOOD)))
    }
}
