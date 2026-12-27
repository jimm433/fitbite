package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutrientEdits
import app.fitbite.core.model.NutrientField
import app.fitbite.core.model.Nutrients
import app.fitbite.core.model.nutrients
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NutrientsTest {
    private fun quick(n: Nutrients?) = DiaryMath.quickEntry("便當", 700.0, MealType.LUNCH, 1, 0, nutrients = n)
    private fun edits(vararg typed: Pair<NutrientField, String>) =
        typed.fold(NutrientEdits.NONE) { all, (f, text) -> NutrientEdits.edit(all, f, text) }

    /** 店家只公布熱量和糖的飲料。 */
    private val drink = Food("BPx", "珍奶", "", "", "超商・飲料", 400.0, null, null, null, 40.0, null, null, FoodSource.BRAND, servingG = 100.0, servingUnit = "杯")

    @Test fun filledOnesCountAndBlankStaysUnknown() {
        val n = NutrientEdits.apply(edits(NutrientField.PROTEIN to "30", NutrientField.CARB to "80.5", NutrientField.SUGAR to "0", NutrientField.SODIUM to "900"), Nutrients())!!
        assertEquals(Nutrients(30.0, 80.5, null, 0.0, null, 900.0), n)
        val e = quick(n)
        assertEquals(n, e.nutrients)
        assertEquals(DiaryMath.Totals(700, 30, 81, 0, DiaryMath.PartialMacros(fat = true)), DiaryMath.totals(listOf(e)))
        assertEquals(DiaryMath.Micro(900, partial = false), DiaryMath.micros(listOf(e)).sodiumMg)
        assertNull(DiaryMath.micros(listOf(e)).fiberG.amount)
    }

    @Test fun badInputIsRejected() {
        assertNull(NutrientEdits.apply(edits(NutrientField.PROTEIN to "."), Nutrients()))
        assertNull(NutrientEdits.apply(edits(NutrientField.CARB to "1001"), Nutrients()))
        assertNull(NutrientEdits.apply(edits(NutrientField.SODIUM to "20001"), Nutrients()))
    }

    @Test fun untouchedFieldsKeepTheirExactValue() {
        val base = Nutrients(proteinG = 12.3456, fatG = 5.0)
        assertEquals("12.3", NutrientEdits.text(NutrientEdits.NONE, NutrientField.PROTEIN, base))
        assertEquals(base, NutrientEdits.apply(edits(NutrientField.PROTEIN to "12.3"), base))
        assertEquals(base.copy(carbG = 40.0), NutrientEdits.apply(edits(NutrientField.CARB to "40"), base))
        assertNull(NutrientEdits.apply(edits(NutrientField.PROTEIN to ""), base)!!.proteinG)
    }

    @Test fun unknownIsNeverShownAsZero() {
        val milkTea = DiaryMath.entryFor(drink, 100.0, MealType.SNACK, 1, 0)
        val alone = DiaryMath.totals(listOf(milkTea))
        assertEquals("—", DiaryMath.amount(alone.proteinG, alone.partial.protein))
        val both = DiaryMath.totals(listOf(milkTea, quick(Nutrients(30.0, 80.0, 20.0))))
        assertEquals("30+", DiaryMath.amount(both.proteinG, both.partial.protein))
        assertEquals("0", DiaryMath.amount(0, partial = false))
        assertTrue(BrandMenu.total(listOf(drink), mapOf("BPx" to 1)).partial.protein)
    }

    /** 自己補的只補缺的，不會蓋掉店家公布的。 */
    @Test fun filledValuesOnlyFillGaps() {
        assertEquals(setOf(NutrientField.PROTEIN, NutrientField.CARB, NutrientField.FAT, NutrientField.FIBER, NutrientField.SODIUM), NutrientField.missingIn(Nutrients(sugarG = 40.0)).toSet())
        assertTrue(NutrientField.missingIn(Nutrients(1.0, 1.0, 1.0)).isEmpty())
        val e = DiaryMath.entryFor(drink, 200.0, MealType.SNACK, 1, 0, filled = Nutrients(proteinG = 6.0, sugarG = 1.0))
        assertEquals(Nutrients(proteinG = 6.0, sugarG = 80.0), e.nutrients)
    }

    @Test fun countsEntriesWithoutMacros() {
        val full = Nutrients(10.0, 20.0, 5.0)
        val water = quick(null).copy(kcal = 0.0)
        assertEquals(2, DiaryMath.missingMacros(listOf(quick(null), quick(full), quick(full.copy(fatG = null)), water)))
    }
}
