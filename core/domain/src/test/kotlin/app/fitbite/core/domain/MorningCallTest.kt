package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MorningCallTest {
    @Test
    fun wakeDay_isTomorrow() {
        assertEquals(101L, MorningCall.wakeDayFor(100L))
    }

    @Test
    fun isDue_onlyFromSevenOnWakeDay() {
        assertFalse(MorningCall.isDue(101L, 100L, 23))
        assertFalse(MorningCall.isDue(101L, 101L, 6))
        assertTrue(MorningCall.isDue(101L, 101L, 7))
        assertTrue(MorningCall.isDue(101L, 102L, 0))
        assertTrue(MorningCall.isDue(null, 100L, 0))
    }

    @Test
    fun shouldNotify_onlyThatMorning() {
        assertTrue(MorningCall.shouldNotify(101L, 101L, 8))
        assertFalse(MorningCall.shouldNotify(101L, 101L, 6))
        assertFalse(MorningCall.shouldNotify(101L, 102L, 8))
        assertFalse(MorningCall.shouldNotify(null, 101L, 8))
    }
}
