package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GratefulBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(gratefulsSent = 5)).first { it.id == "grateful_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(gratefulsReceived = 2)).first { it.id == "grateful_recv_5" }.current)
        assertEquals("🌻 今天有 2 位好友跟你交換感謝的事", CareHint.gratefulLine(2))
        assertNull(CareHint.gratefulLine(0))
        assertEquals("📨 對方最近跟你交換感謝的事 2 次 🌻", FriendMemories.gratefulsReceived(listOf(FriendInteraction.GRATEFUL, FriendInteraction.GRATEFUL)))
        assertNull(FriendMemories.gratefulsReceived(listOf(FriendInteraction.GRATEFUL)))
    }
}
