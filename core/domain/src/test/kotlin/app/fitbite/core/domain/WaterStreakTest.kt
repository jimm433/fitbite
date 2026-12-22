package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WaterStreakTest {
    @Test
    fun countsFromTodayWhenDone() {
        assertEquals(3, Hydration.streak(setOf(8L, 9L, 10L, 5L), 10L))
    }

    @Test
    fun todayNotYetDoneCountsFromYesterday() {
        assertEquals(2, Hydration.streak(setOf(8L, 9L), 10L))
    }

    @Test
    fun brokenStreakIsZero() {
        assertEquals(0, Hydration.streak(setOf(7L), 10L))
    }
}
