package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScentTalkBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(scentTalksSent = 5)).first { it.id == "scent_talk_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(scentTalksReceived = 2)).first { it.id == "scent_talk_recv_5" }.current)
        assertEquals("🌸 今天有 2 位好友跟你聊喜歡的香味", CareHint.scentTalkLine(2))
        assertNull(CareHint.scentTalkLine(0))
        assertEquals("📨 對方最近跟你聊香味 2 次 🌸", FriendMemories.scentTalksReceived(listOf(FriendInteraction.SCENT_TALK, FriendInteraction.SCENT_TALK)))
        assertNull(FriendMemories.scentTalksReceived(listOf(FriendInteraction.SCENT_TALK)))
    }
}
