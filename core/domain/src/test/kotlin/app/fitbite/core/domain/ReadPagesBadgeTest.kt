package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadPagesBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(readPagesSent = 5)).first { it.id == "read_pages_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(readPagesReceived = 2)).first { it.id == "read_pages_recv_5" }.current)
        assertEquals("📖 今天有 2 位好友揪你讀幾頁書", CareHint.readPagesLine(2))
        assertNull(CareHint.readPagesLine(0))
        assertEquals("📨 對方最近揪你讀幾頁書 2 次 📖", FriendMemories.readPagesReceived(listOf(FriendInteraction.READ_PAGES, FriendInteraction.READ_PAGES)))
        assertNull(FriendMemories.readPagesReceived(listOf(FriendInteraction.READ_PAGES)))
    }
}
