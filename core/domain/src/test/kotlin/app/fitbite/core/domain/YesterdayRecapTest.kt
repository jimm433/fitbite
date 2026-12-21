package app.fitbite.core.domain

import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YesterdayRecapTest {
    @Test
    fun onlyInTheMorning() {
        assertNull(YesterdayRecap.line(listOf(MealType.LUNCH), true, 12))
    }

    @Test
    fun allMealsAndWater() {
        val all = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER, MealType.SNACK)
        assertEquals("昨天三餐都有記錄，喝水也達標了 💧，今天也一起加油！", YesterdayRecap.line(all, true, 8))
    }

    @Test
    fun someMeals() {
        assertEquals("昨天記錄了 1 餐，今天也一起加油！", YesterdayRecap.line(listOf(MealType.DINNER), false, 7))
    }

    @Test
    fun restDay() {
        assertEquals("昨天休息了一天，今天從早餐開始就好", YesterdayRecap.line(emptyList(), false, 6))
    }
}
