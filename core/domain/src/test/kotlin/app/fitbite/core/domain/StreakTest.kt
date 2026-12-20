package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StreakTest {
    @Test fun empty() = assertEquals(0, Streak.current(emptySet(), 100))
    @Test fun todayOnly() = assertEquals(1, Streak.current(setOf(100), 100))
    @Test fun countsBack() = assertEquals(3, Streak.current(setOf(98, 99, 100), 100))
    @Test fun notYetToday() = assertEquals(2, Streak.current(setOf(98, 99), 100))
    @Test fun oneMissedDayIsARestDay() = assertEquals(3, Streak.current(setOf(96, 97, 99), 100))
    @Test fun yesterdayRestKeepsStreak() = assertEquals(2, Streak.current(setOf(97, 98), 100))
    @Test fun twoMissedDaysBreak() = assertEquals(1, Streak.current(setOf(95, 96, 99), 100))
    @Test fun twoRestsInAWeekBreak() = assertEquals(3, Streak.current(setOf(92, 93, 95, 97, 98), 98))
    @Test fun restsAWeekApartAreFine() = assertEquals(12, Streak.current(((83L..90L) + (92L..96L)).toSet() - 84L, 96))
    @Test fun oldOnly() = assertEquals(0, Streak.current(setOf(90, 91), 100))
}
