package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeKitchenComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(recipesSent = 1, cooksSent = 2, mealPrepsSent = 1)).first { it.id == "recipe_kitchen_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(recipesReceived = 1, mealPrepsReceived = 1)).first { it.id == "recipe_kitchen_recv_trio" }.current)
    }
}
