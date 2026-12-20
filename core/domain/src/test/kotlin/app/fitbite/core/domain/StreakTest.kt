package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StreakTest {
    @Test fun empty() = assertEquals(0, Streak.current(emptySet(), 100))
    @Test fun todayOnly() = assertEquals(1, Streak.current(setOf(100), 100))
    @Test fun countsBack() = assertEquals(3, Streak.current(setOf(98, 99, 100), 100))
    @Test fun notYetToday() = assertEquals(2, Streak.current(setOf(98, 99), 100))
    @Test fun gapBreaks() = assertEquals(1, Streak.current(setOf(96, 97, 99), 100))
    @Test fun oldOnly() = assertEquals(0, Streak.current(setOf(90, 91), 100))
}
