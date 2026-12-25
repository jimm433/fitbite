package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComfortItemBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(comfortItemsSent = 5)).first { it.id == "comfort_item_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(comfortItemsReceived = 2)).first { it.id == "comfort_item_recv_5" }.current)
        assertEquals("🧸 今天有 2 位好友跟你分享療癒小物", CareHint.comfortItemLine(2))
        assertNull(CareHint.comfortItemLine(0))
        assertEquals("📨 對方最近跟你分享療癒小物 2 次 🧸", FriendMemories.comfortItemsReceived(listOf(FriendInteraction.COMFORT_ITEM, FriendInteraction.COMFORT_ITEM)))
        assertNull(FriendMemories.comfortItemsReceived(listOf(FriendInteraction.COMFORT_ITEM)))
    }
}
