package app.fitbite.core.domain

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

class PetGrowthTest {
    @Test
    fun startsAtLevelOne() {
        val l = PetGrowth.of(0)
        assertEquals(1, l.level)
        assertEquals(3, l.daysToNext)
    }

    @Test
    fun levelsUpAtThreshold() {
        assertEquals(1, PetGrowth.of(2).level)
        assertEquals(2, PetGrowth.of(3).level)
        assertEquals(4, PetGrowth.of(14).level)
    }

    @Test
    fun progressWithinLevel() {
        val l = PetGrowth.of(10) // 7..14
        assertEquals(3, l.level)
        assertEquals(3, l.progressDays)
        assertEquals(7, l.levelSpanDays)
        assertEquals(4, l.daysToNext)
    }

    @Test
    fun maxLevel() {
        val l = PetGrowth.of(1000)
        assertEquals(PetGrowth.maxLevel, l.level)
        assertTrue(l.isMax)
        assertNull(l.daysToNext)
        assertEquals(1f, l.fraction, 0f)
    }

    @Test
    fun negativeIsClamped() {
        assertEquals(1, PetGrowth.of(-5).level)
    }
}
