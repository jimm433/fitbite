package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MealShareTest {
    @Test
    fun namesAreDedupedTrimmedAndCapped() {
        val names = MealShare.names(listOf(" 雞腿便當 ", "雞腿便當", "", "珍珠奶茶（大杯半糖少冰加椰果和布丁）", "a", "b", "c", "d", "e"))
        assertEquals(6, names.size)
        assertEquals("雞腿便當", names[0])
        assertEquals("珍珠奶茶（大杯半糖少冰加椰果和布…", names[1])
        assertEquals("今天吃了：雞腿便當、a", MealShare.summary(listOf("雞腿便當", "a")))
    }

    @org.junit.Test
    fun findsCommonMeals() {
        val c = MealShare.common(listOf("茶葉蛋", "Latte ", "白飯"), listOf("latte", "茶葉蛋", "麵"))
        org.junit.Assert.assertEquals(listOf("茶葉蛋", "Latte"), c)
        org.junit.Assert.assertEquals("你們今天都吃了 茶葉蛋、Latte", MealShare.commonLine(c))
        org.junit.Assert.assertNull(MealShare.commonLine(MealShare.common(listOf("飯"), emptyList())))
    }
}
