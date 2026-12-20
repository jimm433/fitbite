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
}
