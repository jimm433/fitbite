package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class MealRouletteTest {
    @Test
    fun emptyGivesNull() {
        assertNull(MealRoulette.pick(emptyList<String>(), null))
    }

    @Test
    fun neverRepeatsLastWhenThereIsAChoice() {
        val r = Random(1)
        repeat(50) { assertNotEquals("飯", MealRoulette.pick(listOf("飯", "麵"), "飯", r)) }
    }

    @Test
    fun singleItemStillPicked() {
        assertEquals("飯", MealRoulette.pick(listOf("飯"), "飯"))
    }
}
