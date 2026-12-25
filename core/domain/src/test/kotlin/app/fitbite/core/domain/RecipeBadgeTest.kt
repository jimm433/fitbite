package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(recipesSent = 5)).first { it.id == "recipe_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(recipesReceived = 2)).first { it.id == "recipe_recv_5" }.current)
        assertEquals("🍳 今天有 2 位好友跟你分享食譜", CareHint.recipeLine(2))
        assertNull(CareHint.recipeLine(0))
        assertEquals("📨 對方最近跟你分享食譜 2 次 🍳", FriendMemories.recipesReceived(listOf(FriendInteraction.RECIPE, FriendInteraction.RECIPE)))
        assertNull(FriendMemories.recipesReceived(listOf(FriendInteraction.RECIPE)))
    }
}
