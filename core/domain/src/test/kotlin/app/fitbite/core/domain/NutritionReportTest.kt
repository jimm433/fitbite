package app.fitbite.core.domain

import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutritionTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionReportTest {
    private val target = NutritionTarget(kcal = 1800, proteinG = 90, carbG = 220, fatG = 60)
    private fun e(day: Long, meal: MealType, kcal: Double, p: Double) =
        DiaryEntry(epochDay = day, mealType = meal, foodId = null, name = "x", grams = null, kcal = kcal, proteinG = p, carbG = 50.0, fatG = 10.0, createdAtMillis = 0)

    @Test fun empty() {
        assertNull(NutritionReport.of(emptyList(), 0, 6, target))
    }

    @Test fun averagesAndTips() {
        val entries = (0L..3L).flatMap { d -> listOf(e(d, MealType.LUNCH, 600.0, 20.0), e(d, MealType.DINNER, 600.0, 20.0)) } +
            e(9, MealType.BREAKFAST, 300.0, 10.0)
        val s = NutritionReport.of(entries, 0, 6, target)!!
        assertEquals(4, s.loggedDays)
        assertEquals(40, s.macros[0].averageG)
        assertEquals(44, s.macros[0].percent)
        assertEquals(50, s.meals.first { it.meal == MealType.LUNCH }.percent)
        assertEquals(600, s.meals.first { it.meal == MealType.DINNER }.averageKcal)
        assertEquals(0, s.breakfastDays)
        assertEquals(2, s.tips.size)
        assertTrue(s.tips[0].contains("44%"))
    }

    /** 只記熱量、沒填蛋白質的，不能當成沒吃到蛋白質。 */
    @Test fun unknownProteinIsNotLowProtein() {
        val entries = (0L..3L).map { e(it, MealType.BREAKFAST, 600.0, 0.0).copy(proteinG = null) }
        val s = NutritionReport.of(entries, 0, 6, target)!!
        assertEquals(4, s.missingMacros)
        assertTrue(s.tips.isEmpty())
    }

    @Test fun noTipsWhenFewDays() {
        val s = NutritionReport.of(listOf(e(0, MealType.LUNCH, 500.0, 5.0)), 0, 6, target)!!
        assertTrue(s.tips.isEmpty())
    }
}
