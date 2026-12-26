package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EatOutSuggestTest {
    private fun f(id: String, name: String, cat: String, kcalServing: Double, protein: Double, g: Double = 200.0) = Food(
        id = id, nameZh = name, alias = "", nameEn = "", category = cat,
        kcalPer100g = kcalServing / g * 100, proteinG = protein / g * 100, fatG = null, carbG = null,
        sugarG = null, fiberG = null, sodiumMg = null, source = FoodSource.COMMON, servingG = g, servingUnit = "碗",
    )
    private val commons = listOf(
        f("C1", "雞肉飯", "飯類", 420.0, 18.0),
        f("C2", "滷肉飯", "飯類", 450.0, 12.0),
        f("C3", "陽春麵", "麵類", 350.0, 10.0),
        f("C4", "雞腿便當", "便當", 900.0, 40.0),
        f("C5", "蛋餅", "早餐", 320.0, 10.0),
    )

    @Test fun lunchWithinBudget() {
        val r = NextMeal.eatOut(commons, 500, 30, breakfast = false, light = false)
        assertEquals(listOf("雞肉飯", "陽春麵"), r.map { it.food.nameZh })
        assertEquals(420, r[0].kcal)
        assertEquals("碗", r[0].unit)
    }

    @Test fun breakfastAndLight() {
        assertEquals(listOf("蛋餅"), NextMeal.eatOut(commons, 400, 0, breakfast = true, light = false).map { it.food.nameZh })
        assertTrue(NextMeal.eatOut(commons, 500, 30, breakfast = false, light = true).isEmpty())
    }
}
