package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.MealType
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

    @Test fun mealsAheadByHour() {
        assertEquals(listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER), NextMeal.mealsAhead(8))
        assertEquals(listOf(MealType.LUNCH, MealType.DINNER), NextMeal.mealsAhead(12))
        assertEquals(listOf(MealType.DINNER), NextMeal.mealsAhead(18))
        assertEquals(listOf(MealType.DINNER), NextMeal.mealsAhead(21))
        assertTrue(NextMeal.mealsAhead(22).isEmpty())
    }

    @Test fun loggedMealsAreNotAhead() {
        assertEquals(listOf(MealType.LUNCH, MealType.DINNER), NextMeal.mealsAhead(8, setOf(MealType.BREAKFAST)))
        assertEquals(listOf(MealType.DINNER), NextMeal.mealsAhead(12, setOf(MealType.LUNCH)))
        assertTrue(NextMeal.mealsAhead(18, setOf(MealType.DINNER)).isEmpty())
        assertEquals(listOf(MealType.DINNER), NextMeal.mealsAhead(18, setOf(MealType.SNACK)))
    }

    @Test fun afterLunchTheRestIsForDinner() {
        val plan = NextMeal.plan(listOf(chicken), 650, 30, hour = 13, logged = setOf(MealType.BREAKFAST, MealType.LUNCH))
        assertEquals(MealType.DINNER, plan.meal)
        assertEquals(650, plan.mealBudgetKcal)
    }

    /** 已經吃超過也還是推薦一頓像樣的晚餐，不叫人餓肚子。 */
    @Test fun overBudgetStillGetsAMeal() {
        val plan = NextMeal.plan(listOf(chicken), -200, 0, hour = 18)
        assertEquals(350, plan.mealBudgetKcal)
        assertTrue(plan.gentle)
        assertEquals(false, plan.light)
    }

    @Test fun dinnerDoneOnlySuggestsSnacks() {
        val plan = NextMeal.plan(listOf(banana), 900, 0, hour = 19, logged = setOf(MealType.DINNER))
        assertTrue(plan.light)
        assertEquals(null, plan.meal)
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
