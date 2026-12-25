package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamPlaceBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(placesSent = 5)).first { it.id == "place_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(placesReceived = 2)).first { it.id == "place_recv_5" }.current)
        assertEquals("🗺️ 今天有 2 位好友跟你聊想去的地方", CareHint.placeLine(2))
        assertNull(CareHint.placeLine(0))
        assertEquals("📨 對方最近跟你聊想去的地方 2 次 🗺️", FriendMemories.placesReceived(listOf(FriendInteraction.DREAM_PLACE, FriendInteraction.DREAM_PLACE)))
        assertNull(FriendMemories.placesReceived(listOf(FriendInteraction.DREAM_PLACE)))
    }
}
