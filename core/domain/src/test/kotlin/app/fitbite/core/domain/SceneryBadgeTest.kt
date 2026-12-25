package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneryBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(sceneriesSent = 5)).first { it.id == "scenery_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(sceneriesReceived = 2)).first { it.id == "scenery_recv_5" }.current)
        assertEquals("🏞️ 今天有 2 位好友跟你分享風景", CareHint.sceneryLine(2))
        assertNull(CareHint.sceneryLine(0))
        assertEquals("📨 對方最近跟你分享風景 2 次 🏞️", FriendMemories.sceneriesReceived(listOf(FriendInteraction.SCENERY, FriendInteraction.SCENERY)))
        assertNull(FriendMemories.sceneriesReceived(listOf(FriendInteraction.SCENERY)))
    }
}
