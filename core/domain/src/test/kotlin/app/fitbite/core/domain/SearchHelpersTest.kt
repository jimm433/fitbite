package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchHelpersTest {
    private val names = listOf("雞胸肉", "雞腿飯", "珍珠奶茶（半糖）", "牛肉麵", "滷肉飯", "蘋果")

    private fun best(q: String) = FuzzyFood.best(q, names) { listOf(it) }

    @Test fun typosFindTheRightFood() {
        assertEquals("雞胸肉", best("雞胸肋").first())
        assertEquals("牛肉麵", best("牛麵肉").first())
        assertEquals("珍珠奶茶（半糖）", best("珍珠奶荼").first())
        assertEquals("滷肉飯", best("魯肉飯").first())
    }

    @Test fun unrelatedWordsFindNothing() {
        assertTrue(best("披薩").isEmpty())
        assertTrue(best("雞").isEmpty())
    }

    @Test fun swappedCharactersCountOnce() {
        assertEquals(1, FuzzyFood.editDistance("牛肉麵", "牛麵肉"))
        assertEquals(0, FuzzyFood.editDistance("飯", "飯"))
    }

    private fun food(id: String, source: FoodSource, kcal: Double, protein: Double, serving: Double? = null) = Food(
        id = id, nameZh = id, alias = "", nameEn = "", category = "", kcalPer100g = kcal, proteinG = protein,
        fatG = null, carbG = null, sugarG = null, fiberG = null, sodiumMg = null, source = source, servingG = serving,
    )

    @Test fun filters() {
        val chicken = food("雞胸", FoodSource.TFDA, 104.0, 22.0)
        val rice = food("便當", FoodSource.COMMON, 150.0, 6.0, 500.0)
        val mine = food("自製", FoodSource.USER, 60.0, 1.0)
        val all = listOf(chicken, rice, mine)
        assertEquals(all, FoodFilter.apply(all, emptySet()))
        assertEquals(listOf(rice, mine), FoodFilter.apply(all, setOf(FoodFilter.EAT_OUT, FoodFilter.MINE)))
        assertEquals(listOf(chicken), FoodFilter.apply(all, setOf(FoodFilter.HIGH_PROTEIN)))
        assertEquals(listOf(mine), FoodFilter.apply(all, setOf(FoodFilter.LOW_KCAL)))
    }

    @Test fun habitsIgnoreEmptyDays() {
        val s = HabitReport.of(mapOf(1L to 2000, 2L to 0, 3L to 1000), 1800, mapOf(1L to 8000L, 2L to 4000L))
        assertEquals(1500, s.waterAverageMl)
        assertEquals(1, s.waterGoalDays)
        assertEquals(6000, s.stepsAverage)
        assertEquals(8000, s.stepsBest)
        assertNull(HabitReport.of(emptyMap(), 1800, emptyMap()).waterAverageMl)
        assertTrue(HabitReport.of(emptyMap(), 1800, emptyMap()).isEmpty)
    }

    @Test fun ninetyDaysGroupIntoWeeks() {
        val s = WeeklyReport.summarize((11L..100L).associateWith { 2000.0 }, 100, 2000, 90)
        val bars = WeeklyReport.weeklyBars(s.days)
        assertEquals(13, bars.size)
        assertEquals(2000, bars.last().kcal)
        assertEquals(100L, bars.last().epochDay)
    }
}
