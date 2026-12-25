package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LookForwardBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(lookForwardsSent = 5)).first { it.id == "look_forward_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(lookForwardsReceived = 2)).first { it.id == "look_forward_recv_5" }.current)
        assertEquals("🌈 今天有 2 位好友跟你分享期待的事", CareHint.lookForwardLine(2))
        assertNull(CareHint.lookForwardLine(0))
        assertEquals("📨 對方最近跟你分享期待的事 2 次 🌈", FriendMemories.lookForwardsReceived(listOf(FriendInteraction.LOOK_FORWARD, FriendInteraction.LOOK_FORWARD)))
        assertNull(FriendMemories.lookForwardsReceived(listOf(FriendInteraction.LOOK_FORWARD)))
    }
}
