package app.fitbite.core.domain

import app.fitbite.core.domain.DrinkCalculator.Base
import app.fitbite.core.domain.DrinkCalculator.Ice
import app.fitbite.core.domain.DrinkCalculator.Size
import app.fitbite.core.domain.DrinkCalculator.Sugar
import app.fitbite.core.domain.DrinkCalculator.Topping
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrinkCalculatorTest {
    @Test fun macrosAddUpToTheSameKcal() {
        DrinkCalculator.Base.entries.forEach { base ->
            val toppings = setOf(DrinkCalculator.Topping.PEARL, DrinkCalculator.Topping.CREAM_CAP)
            val args = { m: DrinkCalculator.Size -> DrinkCalculator.macros(base, DrinkCalculator.Sugar.HALF, DrinkCalculator.Ice.LESS, m, toppings) }
            DrinkCalculator.Size.entries.forEach { size ->
                val m = args(size)
                val kcal = DrinkCalculator.kcal(base, DrinkCalculator.Sugar.HALF, DrinkCalculator.Ice.LESS, size, toppings)
                assertEquals(kcal.toDouble(), m.proteinG * 4 + m.carbG * 4 + m.fatG * 9, 0.6)
            }
        }
        val plain = DrinkCalculator.macros(DrinkCalculator.Base.TEA, DrinkCalculator.Sugar.FULL, DrinkCalculator.Ice.NORMAL, DrinkCalculator.Size.LARGE, emptySet())
        assertEquals(48.0, plain.carbG, 0.01)
    }

    @Test
    fun unsweetenedTeaIsZero() {
        assertEquals(0, DrinkCalculator.kcal(Base.TEA, Sugar.NONE, Ice.NORMAL, Size.LARGE, emptySet()))
    }

    @Test
    fun fullSugarLargeTea() {
        assertEquals(192, DrinkCalculator.kcal(Base.TEA, Sugar.FULL, Ice.NORMAL, Size.LARGE, emptySet()))
    }

    @Test
    fun pearlMilkTeaHalfSugar() {
        // (210 + 96) * 1.0 + 150
        assertEquals(456, DrinkCalculator.kcal(Base.FRESH_MILK_TEA, Sugar.HALF, Ice.NORMAL, Size.LARGE, setOf(Topping.PEARL)))
    }

    @Test
    fun lessIceAndSmallerCupScale() {
        val large = DrinkCalculator.kcal(Base.MILK_TEA, Sugar.HALF, Ice.NORMAL, Size.LARGE, emptySet())
        val medium = DrinkCalculator.kcal(Base.MILK_TEA, Sugar.HALF, Ice.NORMAL, Size.MEDIUM, emptySet())
        val noIce = DrinkCalculator.kcal(Base.MILK_TEA, Sugar.HALF, Ice.NONE, Size.LARGE, emptySet())
        assertTrue(medium < large)
        assertTrue(noIce > large)
    }

    @Test
    fun nameListsToppingsInOrder() {
        val name = DrinkCalculator.name(
            Base.FRESH_MILK_TEA, Sugar.HALF, Ice.LESS, Size.LARGE, setOf(Topping.PUDDING, Topping.PEARL),
        )
        assertEquals("珍珠布丁鮮奶茶（大杯・半糖・少冰）", name)
    }
}
