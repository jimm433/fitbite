package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmallWinBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(smallWinsSent = 5)).first { it.id == "small_win_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(smallWinsReceived = 2)).first { it.id == "small_win_recv_5" }.current)
        assertEquals("👣 今天有 2 位好友跟你分享小進步", CareHint.smallWinLine(2))
        assertNull(CareHint.smallWinLine(0))
        assertEquals("📨 對方最近跟你分享小進步 2 次 👣", FriendMemories.smallWinsReceived(listOf(FriendInteraction.SMALL_WIN, FriendInteraction.SMALL_WIN)))
        assertNull(FriendMemories.smallWinsReceived(listOf(FriendInteraction.SMALL_WIN)))
    }
}
