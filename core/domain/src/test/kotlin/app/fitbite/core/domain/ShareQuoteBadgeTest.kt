package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareQuoteBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(quotesSharedSent = 5)).first { it.id == "share_quote_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(quotesSharedReceived = 2)).first { it.id == "share_quote_recv_5" }.current)
        assertEquals("🔖 今天有 2 位好友跟你分享喜歡的話", CareHint.shareQuoteLine(2))
        assertNull(CareHint.shareQuoteLine(0))
        assertEquals("📨 對方最近跟你分享喜歡的話 2 次 🔖", FriendMemories.quotesSharedReceived(listOf(FriendInteraction.SHARE_QUOTE, FriendInteraction.SHARE_QUOTE)))
        assertNull(FriendMemories.quotesSharedReceived(listOf(FriendInteraction.SHARE_QUOTE)))
    }
}
