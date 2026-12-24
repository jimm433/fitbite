package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MealPrepExtrasTest {
    @Test fun badgesLineMemory() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, mealPrepsSent = 3, mealPrepsReceived = 3),
        )
        assertTrue(b.first { it.id == "meal_prep_3" }.unlocked)
        assertTrue(b.first { it.id == "meal_prep_recv_3" }.unlocked)
        assertEquals("🍱 今天有 1 位好友揪你準備下週便當", CareHint.mealPrepLine(1))
        assertEquals("📨 對方最近揪你準備便當 2 次 🍱", FriendMemories.mealPrepsReceived(List(2) { FriendInteraction.MEAL_PREP }))
    }
}
