package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BreakfastTalkBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(breakfastTalksSent = 5)).first { it.id == "breakfast_talk_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(breakfastTalksReceived = 2)).first { it.id == "breakfast_talk_recv_5" }.current)
        assertEquals("🥐 今天有 2 位好友跟你聊喜歡的早餐", CareHint.breakfastTalkLine(2))
        assertNull(CareHint.breakfastTalkLine(0))
        assertEquals("📨 對方最近跟你聊早餐 2 次 🥐", FriendMemories.breakfastTalksReceived(listOf(FriendInteraction.BREAKFAST_TALK, FriendInteraction.BREAKFAST_TALK)))
        assertNull(FriendMemories.breakfastTalksReceived(listOf(FriendInteraction.BREAKFAST_TALK)))
    }
}
