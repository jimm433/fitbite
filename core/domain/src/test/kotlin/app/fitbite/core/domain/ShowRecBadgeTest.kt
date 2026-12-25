package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShowRecBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(showRecsSent = 5)).first { it.id == "show_rec_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(showRecsReceived = 2)).first { it.id == "show_rec_recv_5" }.current)
        assertEquals("🎬 今天有 2 位好友跟你推薦好劇", CareHint.showRecLine(2))
        assertNull(CareHint.showRecLine(0))
        assertEquals("📨 對方最近跟你推薦好劇 2 次 🎬", FriendMemories.showRecsReceived(listOf(FriendInteraction.SHOW_REC, FriendInteraction.SHOW_REC)))
        assertNull(FriendMemories.showRecsReceived(listOf(FriendInteraction.SHOW_REC)))
    }
}
