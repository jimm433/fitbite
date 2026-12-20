package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NextMealTest {
    private fun food(id: String, cat: String, kcal: Double, protein: Double) = Food(
        id = id, nameZh = id, alias = "", nameEn = "", category = cat, kcalPer100g = kcal,
        proteinG = protein, fatG = null, carbG = null, sugarG = null, fiberG = null, sodiumMg = null,
        source = FoodSource.TFDA,
    )

    private val chicken = food("雞胸肉", "肉類", 104.0, 22.4)
    private val tofu = food("板豆腐", "豆類", 88.0, 8.5)
    private val banana = food("香蕉", "水果類", 85.0, 1.5)
    private val rice = food("糙米飯", "穀物類", 180.0, 3.7)

    @Test fun mealsLeftByHour() {
        assertEquals(3, NextMeal.mealsLeft(8))
        assertEquals(2, NextMeal.mealsLeft(12))
        assertEquals(1, NextMeal.mealsLeft(18))
        assertEquals(0, NextMeal.mealsLeft(21))
    }

    @Test fun proteinGapPrefersProteinDense() {
        val plan = NextMeal.plan(listOf(banana, rice, tofu, chicken), remainingKcal = 1200, proteinGapG = 60, hour = 12)
        assertEquals("雞胸肉", plan.suggestions.first().food.nameZh)
        assertEquals(600, plan.mealBudgetKcal)
    }

    @Test fun portionFitsBudget() {
        val plan = NextMeal.plan(listOf(chicken), remainingKcal = 1200, proteinGapG = 60, hour = 12)
        val s = plan.suggestions.single()
        assertTrue(s.kcal <= 600 * 0.45 + 15)
        assertEquals(0, s.grams % 10)
    }

    @Test fun lateNightIsLight() {
        val plan = NextMeal.plan(listOf(rice, banana), remainingKcal = 800, proteinGapG = 30, hour = 22)
        assertTrue(plan.light)
        assertEquals(200, plan.mealBudgetKcal)
        assertEquals("香蕉", plan.suggestions.first().food.nameZh)
    }

    @Test fun onePerCategory() {
        val chicken2 = food("雞腿", "肉類", 150.0, 18.0)
        val plan = NextMeal.plan(listOf(chicken, chicken2, tofu), 1200, 60, 12)
        assertEquals(plan.suggestions.map { it.food.category }.distinct().size, plan.suggestions.size)
    }
}
