package app.fitbite.core.domain

import app.fitbite.core.model.DayClock
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime


class DayClockTest {
    private val day = LocalDate.of(2026, 12, 26)

    @Test fun midnightIsTheDefault() {
        assertEquals(day, DayClock.dayOf(LocalDateTime.of(2026, 12, 26, 0, 0), 0))
        assertEquals(day.minusDays(1), DayClock.dayOf(LocalDateTime.of(2026, 12, 25, 23, 59), 0))
    }

    @Test fun nightShiftKeepsOneDayTogether() {
        assertEquals(day, DayClock.dayOf(LocalDateTime.of(2026, 12, 26, 16, 0), 16))
        assertEquals(day, DayClock.dayOf(LocalDateTime.of(2026, 12, 27, 3, 0), 16))
        assertEquals(day.minusDays(1), DayClock.dayOf(LocalDateTime.of(2026, 12, 26, 15, 0), 16))
    }

    @Test fun routineHourShiftsOnlyForNightShift() {
        assertEquals(9, DayClock.routineHour(9, 0))
        assertEquals(2, DayClock.routineHour(2, 4))
        assertEquals(6, DayClock.routineHour(16, 16))
        assertEquals(12, DayClock.routineHour(22, 16))
        assertEquals(18, DayClock.routineHour(4, 16))
    }

    @Test fun tripDoesNotBreakStreak() {
        val logged = setOf(90L, 91L, 98L, 99L)
        assertEquals(4, Streak.current(logged, 99, listOf(92L..97L)))
        assertEquals(2, Streak.current(logged, 99, emptyList()))
    }

    @Test fun stillAwayKeepsStreak() = assertEquals(2, Streak.current(setOf(90, 91), 96, listOf(92L..100L)))
}
