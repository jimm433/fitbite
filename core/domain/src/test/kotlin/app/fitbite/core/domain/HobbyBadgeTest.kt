package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HobbyBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(hobbiesSent = 5)).first { it.id == "hobby_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(hobbiesReceived = 2)).first { it.id == "hobby_recv_5" }.current)
        assertEquals("🎨 今天有 2 位好友揪你做喜歡的事", CareHint.hobbyLine(2))
        assertNull(CareHint.hobbyLine(0))
        assertEquals("📨 對方最近揪你做喜歡的事 2 次 🎨", FriendMemories.hobbiesReceived(listOf(FriendInteraction.HOBBY, FriendInteraction.HOBBY)))
        assertNull(FriendMemories.hobbiesReceived(listOf(FriendInteraction.HOBBY)))
    }
}
