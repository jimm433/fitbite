package app.fitbite.core.domain

import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PetCareTest {
    @Test fun needs() {
        val n = PetCare.needs(setOf(MealType.BREAKFAST, MealType.SNACK), 1000, 2000, null)
        assertEquals(2, n.size)
        assertEquals(1 / 3f, n[0].fraction, 0.001f)
        assertEquals("三餐記了 1 餐", n[0].detail)
        assertEquals(0.5f, n[1].fraction, 0.001f)
        val withSteps = PetCare.needs(MealType.entries.toSet(), 2500, 2000, 8000)
        assertTrue(withSteps.all { it.done })
        assertEquals("今天被照顧得好好的，謝謝你 ✨", PetCare.line("卡卡", withSteps, 20))
    }

    @Test fun lines() {
        val n = PetCare.needs(setOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER), 500, 2000, null)
        assertEquals("卡卡有點口渴，一起去喝杯水吧", PetCare.line("卡卡", n, 15))
        val none = PetCare.needs(emptySet(), 0, 2000, null)
        assertTrue(PetCare.line("卡卡", none, 8).startsWith("早安"))
    }

    @Test fun shortLine() {
        val hungry = PetCare.needs(emptySet(), 0, 2000, null)
        assertEquals("肚子餓了", PetCare.shortLine(hungry))
        assertEquals("睡著了", PetCare.shortLine(hungry, sleeping = true))
        assertEquals("好滿足", PetCare.shortLine(PetCare.needs(MealType.entries.toSet(), 2000, 2000, null)))
    }

    @Test fun hearts() {
        assertEquals(listOf(0, 0, 1, 2, 3, 4), listOf(0, 2, 3, 10, 30, 365).map(PetCare::hearts))
    }

    @Test fun bond() {
        assertEquals("剛認識", PetCare.bond(0).stage)
        assertEquals(1, PetCare.bond(2).toNext)
        assertEquals("好朋友", PetCare.bond(10).stage)
        assertNull(PetCare.bond(150).nextAt)
    }
}
