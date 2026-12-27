package app.fitbite.core.domain

import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NutrientsTest {
    private fun quick(n: Nutrients?) = DiaryMath.quickEntry("便當", 700.0, MealType.LUNCH, 1, 0, nutrients = n)

    @Test fun filledOnesCountAndBlankStaysUnknown() {
        val n = NutrientInput.parse(listOf("30", "80.5", "", "0", "", "900"))!!
        assertEquals(Nutrients(30.0, 80.5, null, 0.0, null, 900.0), n)
        val e = quick(n)
        assertEquals(n, e.nutrients)
        assertEquals(DiaryMath.Totals(700, 30, 81, 0), DiaryMath.totals(listOf(e)))
        assertEquals(DiaryMath.Micro(900, partial = false), DiaryMath.micros(listOf(e)).sodiumMg)
        assertNull(DiaryMath.micros(listOf(e)).fiberG.amount)
    }

    @Test fun badInputIsRejected() {
        assertNull(NutrientInput.parse(listOf(".", "", "", "", "", "")))
        assertNull(NutrientInput.parse(listOf("", "1001", "", "", "", "")))
        assertNull(NutrientInput.parse(listOf("", "", "", "", "", "20001")))
    }

    @Test fun untouchedFieldsKeepTheirExactValue() {
        val original = Nutrients(proteinG = 12.3456, fatG = 5.0)
        val texts = NutrientInput.texts(original)
        assertEquals(listOf("12.3", "", "5", "", "", ""), texts)
        assertEquals(original, NutrientInput.parse(texts, original))
        assertEquals(original.copy(carbG = 40.0), NutrientInput.parse(texts.toMutableList().also { it[1] = "40" }, original))
        assertNull(NutrientInput.parse(texts.toMutableList().also { it[0] = "" }, original)!!.proteinG)
    }

    @Test fun countsEntriesWithoutMacros() {
        val full = Nutrients(10.0, 20.0, 5.0)
        val water = quick(null).copy(kcal = 0.0)
        assertEquals(2, DiaryMath.missingMacros(listOf(quick(null), quick(full), quick(full.copy(fatG = null)), water)))
    }
}
