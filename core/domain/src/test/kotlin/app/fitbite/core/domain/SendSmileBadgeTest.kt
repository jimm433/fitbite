package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SendSmileBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(smilesSent = 5)).first { it.id == "send_smile_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(smilesReceived = 2)).first { it.id == "send_smile_recv_5" }.current)
        assertEquals("🙂 今天有 2 位好友送你微笑", CareHint.smileLine(2))
        assertNull(CareHint.smileLine(0))
        assertEquals("📨 對方最近送你微笑 2 次 🙂", FriendMemories.smilesReceived(listOf(FriendInteraction.SEND_SMILE, FriendInteraction.SEND_SMILE)))
        assertNull(FriendMemories.smilesReceived(listOf(FriendInteraction.SEND_SMILE)))
    }
}
