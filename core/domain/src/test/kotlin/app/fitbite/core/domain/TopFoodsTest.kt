package app.fitbite.core.domain

import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Test

class TopFoodsTest {
    private fun e(day: Long, name: String) =
        DiaryEntry(epochDay = day, mealType = MealType.LUNCH, foodId = null, name = name, grams = null, kcal = 0.0, proteinG = null, carbG = null, fatG = null, createdAtMillis = 0)

    @Test
    fun countsWithinWindowAndNeedsTwice() {
        val list = listOf(e(1, "白飯"), e(2, "白飯"), e(3, " 白飯 "), e(2, "雞胸肉"), e(3, "雞胸肉"), e(3, "香蕉"), e(0, "雞胸肉"))
        val top = TopFoods.of(list, 1, 3)
        assertEquals(listOf(TopFoods.Item("白飯", 3), TopFoods.Item("雞胸肉", 2)), top)
    }
}
