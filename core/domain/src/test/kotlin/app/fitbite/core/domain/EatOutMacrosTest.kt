package app.fitbite.core.domain

import app.fitbite.core.domain.EatOutEstimator.Mode
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max

class EatOutMacrosTest {
    /** 每一項的熱量要跟三大營養素換算出來的差不多，避免手誤。 */
    @Test
    fun macrosMatchKcal() {
        Mode.entries.forEach { mode ->
            assertEquals(mode.items.size, mode.items.map { it.key }.distinct().size)
            mode.items.forEach {
                val fromMacros = it.proteinG * 4 + it.carbG * 4 + it.fatG * 9
                assertTrue("${mode.label} ${it.label}", abs(fromMacros - it.kcal) <= max(15.0, it.kcal * 0.1))
            }
        }
    }

    @Test
    fun braisedAddsUp() {
        val counts = mapOf("egg" to 2, "veg" to 1)
        assertEquals(180, EatOutEstimator.kcal(Mode.BRAISED, counts))
        assertEquals(16.0, EatOutEstimator.macros(Mode.BRAISED, counts).proteinG, 1e-6)
        assertEquals("滷味（滷蛋 2 顆、青菜／菇類 1 份）", EatOutEstimator.name(Mode.BRAISED, counts))
    }

    private fun entry(sodium: Double?) = DiaryEntry(
        epochDay = 1, mealType = MealType.LATE_NIGHT, foodId = null, name = "x", grams = null, kcal = 100.0,
        proteinG = 10.0, carbG = null, fatG = null, createdAtMillis = 0, sodiumMg = sodium,
    )

    @Test
    fun microsTellWhenDataIsPartial() {
        val m = DiaryMath.micros(listOf(entry(500.0), entry(null)))
        assertEquals(DiaryMath.Micro(500, partial = true), m.sodiumMg)
        assertNull(m.fiberG.amount)
        assertEquals(DiaryMath.Micro(500, partial = false), DiaryMath.micros(listOf(entry(500.0))).sodiumMg)
    }

    @Test
    fun changingKcalScalesMacros() {
        val e = DiaryMath.rescale(entry(null), null, 200.0, MealType.LATE_NIGHT)
        assertEquals(20.0, e.proteinG!!, 1e-6)
    }
}
