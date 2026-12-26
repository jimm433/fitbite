package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PortionTest {
    private val rice = Food(
        id = "C001", nameZh = "滷肉飯", alias = "", nameEn = "", category = "飯類",
        kcalPer100g = 225.0, proteinG = 6.0, fatG = 9.0, carbG = 29.0, sugarG = null, fiberG = null, sodiumMg = null,
        source = FoodSource.COMMON, servingG = 200.0, servingUnit = "碗",
    )
    private val raw = rice.copy(id = "J1", source = FoodSource.TFDA, servingG = null, servingUnit = null)

    @Test fun servingOptions() {
        assertEquals(200.0, Portion.defaultGrams(rice), 0.0)
        assertEquals(listOf("½ 碗", "1 碗", "1.5 碗", "2 碗"), Portion.options(rice).map { it.label })
        assertEquals(300.0, Portion.options(rice)[2].grams, 0.0)
        assertEquals(450, Portion.kcalPerServing(rice))
    }

    @Test fun gramOptions() {
        assertEquals(100.0, Portion.defaultGrams(raw), 0.0)
        assertEquals("50 g", Portion.options(raw).first().label)
        assertNull(Portion.kcalPerServing(raw))
        assertEquals("120 g", Portion.describe(raw, 120.0))
    }

    @Test fun gramsInInputBox() {
        assertEquals("200", Portion.input(200.0))
        assertEquals("22.5", Portion.input(22.5))
        assertEquals("133.3", Portion.input(400 / 3.0))
        assertEquals(true, Portion.matches(Portion.Option("½ 顆", 27.55), 27.6))
        assertEquals(false, Portion.matches(Portion.Option("½ 顆", 27.5), null))
    }

    @Test fun describe() {
        assertEquals("1 碗（200 g）", Portion.describe(rice, 200.0))
        assertEquals("½ 碗（100 g）", Portion.describe(rice, 100.0))
        assertEquals("約 1.3 碗（260 g）", Portion.describe(rice, 260.0))
    }
}
