package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GroceryBadgesTest {
    @Test fun badgesCardAndMemory() {
        val stats = Achievements.Stats(
            totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
            groceriesSent = 5, groceriesReceived = 5,
        )
        val badges = Achievements.evaluate(stats)
        assertTrue(badges.first { it.id == "grocery_5" }.unlocked)
        assertTrue(badges.first { it.id == "grocery_recv_5" }.unlocked)
        assertEquals("🛒 今天有 1 位好友揪你去買菜", CareHint.groceryLine(1))
        assertNull(CareHint.groceryLine(0))
        assertEquals(
            "📨 對方最近揪你去買菜 3 次 🛒",
            FriendMemories.groceriesReceived(List(3) { FriendInteraction.GROCERY }),
        )
        assertNull(FriendMemories.groceriesReceived(listOf(FriendInteraction.GROCERY)))
    }
}
