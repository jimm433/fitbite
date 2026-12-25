package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThinkingOfYouBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(thinkingOfYouSent = 5)).first { it.id == "thinking_of_you_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(thinkingOfYouReceived = 2)).first { it.id == "thinking_of_you_recv_5" }.current)
        assertEquals("💭 今天有 2 位好友說想到你了", CareHint.thinkingOfYouLine(2))
        assertNull(CareHint.thinkingOfYouLine(0))
        assertEquals("📨 對方最近說想到你 2 次 💭", FriendMemories.thinkingOfYouReceived(listOf(FriendInteraction.THINKING_OF_YOU, FriendInteraction.THINKING_OF_YOU)))
        assertNull(FriendMemories.thinkingOfYouReceived(listOf(FriendInteraction.THINKING_OF_YOU)))
    }
}
