package app.fitbite.core.domain

import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealScanTest {
    private fun raw(name: String? = "白飯", grams: Double? = 200.0, kcal: Double? = 280.0) =
        MealScan.RawItem(name, grams, kcal, 5.0, 60.0, 0.5)

    @Test fun keepsValidItem() {
        val items = MealScan.clean(listOf(raw()))
        assertEquals(1, items.size)
        assertEquals("白飯", items[0].name)
        assertEquals(280.0, items[0].kcal, 0.0)
    }

    @Test fun dropsMissingNameOrKcal() {
        assertTrue(MealScan.clean(listOf(raw(name = " "), raw(kcal = null), raw(kcal = -1.0))).isEmpty())
    }

    @Test fun dropsAbsurdGramsButKeepsItem() {
        val item = MealScan.clean(listOf(raw(grams = 99999.0))).single()
        assertNull(item.grams)
    }

    @Test fun capsCount() {
        assertEquals(12, MealScan.clean(List(30) { raw() }).size)
    }

    @Test fun toEntryHasNoFoodId() {
        val e = MealScan.toEntry(MealScan.clean(listOf(raw())).single(), MealType.LUNCH, 10, 1)
        assertNull(e.foodId)
        assertEquals(MealType.LUNCH, e.mealType)
        assertEquals(200.0, e.grams!!, 0.0)
    }
}
