package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiaryMathTest {
    private val rice = Food(
        id = "A1", nameZh = "白飯", alias = "", nameEn = "", category = "穀物類",
        kcalPer100g = 182.0, proteinG = 3.1, fatG = 0.3, carbG = 41.0,
        sugarG = null, fiberG = null, sodiumMg = null, source = FoodSource.TFDA,
    )

    @Test fun scalesByGrams() {
        val e = DiaryMath.entryFor(rice, 150.0, MealType.LUNCH, 20_000, 0)
        assertEquals(273.0, e.kcal, 0.001)
        assertEquals(4.65, e.proteinG!!, 0.001)
        assertEquals(61.5, e.carbG!!, 0.001)
    }

    @Test fun missingNutrientStaysNull() {
        val e = DiaryMath.entryFor(rice.copy(fatG = null), 100.0, MealType.LUNCH, 0, 0)
        assertNull(e.fatG)
    }

    @Test fun totalsTreatMissingAsZero() {
        val a = DiaryMath.entryFor(rice, 100.0, MealType.LUNCH, 0, 0)
        val b = DiaryMath.quickEntry("", 250.0, MealType.SNACK, 0, 0)
        val t = DiaryMath.totals(listOf(a, b))
        assertEquals(432, t.kcal)
        assertEquals(3, t.proteinG)
        assertEquals("自訂熱量", b.name)
    }

    @Test fun defaultMealByHour() {
        assertEquals(MealType.BREAKFAST, DiaryMath.defaultMealType(7))
        assertEquals(MealType.LUNCH, DiaryMath.defaultMealType(12))
        assertEquals(MealType.SNACK, DiaryMath.defaultMealType(15))
        assertEquals(MealType.DINNER, DiaryMath.defaultMealType(19))
        assertEquals(MealType.LATE_NIGHT, DiaryMath.defaultMealType(23))
        assertEquals(MealType.LATE_NIGHT, DiaryMath.defaultMealType(2))
    }

    @Test fun rescaleByGrams() {
        val e = DiaryMath.entryFor(rice, 100.0, MealType.LUNCH, 0, 0)
        val r = DiaryMath.rescale(e, 200.0, null, MealType.DINNER)
        assertEquals(364.0, r.kcal, 0.001)
        assertEquals(6.2, r.proteinG!!, 0.001)
        assertEquals(MealType.DINNER, r.mealType)
    }

    @Test fun rescaleQuickEntryUsesKcal() {
        val e = DiaryMath.quickEntry("飯糰", 300.0, MealType.SNACK, 0, 0)
        assertEquals(250.0, DiaryMath.rescale(e, null, 250.0, MealType.SNACK).kcal, 0.001)
    }
}
