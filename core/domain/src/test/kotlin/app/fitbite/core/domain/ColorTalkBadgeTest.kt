package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorTalkBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(colorTalksSent = 5)).first { it.id == "color_talk_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(colorTalksReceived = 2)).first { it.id == "color_talk_recv_5" }.current)
        assertEquals("🖍️ 今天有 2 位好友跟你聊喜歡的顏色", CareHint.colorTalkLine(2))
        assertNull(CareHint.colorTalkLine(0))
        assertEquals("📨 對方最近跟你聊顏色 2 次 🖍️", FriendMemories.colorTalksReceived(listOf(FriendInteraction.COLOR_TALK, FriendInteraction.COLOR_TALK)))
        assertNull(FriendMemories.colorTalksReceived(listOf(FriendInteraction.COLOR_TALK)))
    }
}
