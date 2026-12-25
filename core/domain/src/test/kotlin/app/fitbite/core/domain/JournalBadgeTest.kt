package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalBadgeTest {
    @Test fun badgesAndLines() {
        val stats = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
            journalsSent = 5, journalsReceived = 2)
        val badges = Achievements.evaluate(stats)
        assertTrue(badges.first { it.id == "journal_5" }.unlocked)
        assertEquals(2, badges.first { it.id == "journal_recv_5" }.current)
        assertEquals("✍️ 今天有 1 位好友揪你寫一句日記", CareHint.journalLine(1))
        assertNull(CareHint.journalLine(0))
        assertEquals("📨 對方最近揪你寫日記 2 次 ✍️",
            FriendMemories.journalsReceived(List(2) { FriendInteraction.JOURNAL }))
    }
}
