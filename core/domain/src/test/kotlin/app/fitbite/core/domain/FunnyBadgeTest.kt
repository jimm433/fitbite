package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FunnyBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(funniesSent = 5)).first { it.id == "funny_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(funniesReceived = 2)).first { it.id == "funny_recv_5" }.current)
        assertEquals("😄 今天有 2 位好友跟你分享好笑的事", CareHint.funnyLine(2))
        assertNull(CareHint.funnyLine(0))
        assertEquals("📨 對方最近跟你分享好笑的事 2 次 😄", FriendMemories.funniesReceived(listOf(FriendInteraction.FUNNY, FriendInteraction.FUNNY)))
        assertNull(FriendMemories.funniesReceived(listOf(FriendInteraction.FUNNY)))
    }
}
