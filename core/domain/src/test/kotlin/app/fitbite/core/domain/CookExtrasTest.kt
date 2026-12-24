package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CookExtrasTest {
    @Test fun badgesLineMemory() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, cooksSent = 3, cooksReceived = 3),
        )
        assertTrue(b.first { it.id == "cook_3" }.unlocked)
        assertTrue(b.first { it.id == "cook_recv_3" }.unlocked)
        assertEquals("🍳 今天有 1 位好友揪你一起下廚", CareHint.cookLine(1))
        assertEquals("📨 對方最近揪你下廚 2 次 🍳", FriendMemories.cooksReceived(List(2) { FriendInteraction.COOK }))
    }
}
