package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnNewBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(learnNewSent = 5)).first { it.id == "learn_new_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(learnNewReceived = 2)).first { it.id == "learn_new_recv_5" }.current)
        assertEquals("💡 今天有 2 位好友約你學點新東西", CareHint.learnNewLine(2))
        assertNull(CareHint.learnNewLine(0))
        assertEquals("📨 對方最近約你學點新東西 2 次 💡", FriendMemories.learnNewReceived(listOf(FriendInteraction.LEARN_NEW, FriendInteraction.LEARN_NEW)))
        assertNull(FriendMemories.learnNewReceived(listOf(FriendInteraction.LEARN_NEW)))
    }
}
