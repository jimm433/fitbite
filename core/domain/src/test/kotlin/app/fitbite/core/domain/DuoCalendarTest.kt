package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DuoCalendarTest {
    @Test
    fun alignsToMondayAndMarksFuture() {
        // 2026-12-23 是星期三
        val today = LocalDate.of(2026, 12, 23).toEpochDay()
        val monday = LocalDate.of(2026, 12, 21).toEpochDay()
        val grid = DuoCalendar.weeks(setOf(monday, today), today, weeks = 2)
        assertEquals(2, grid.size)
        val thisWeek = grid.last()
        assertEquals(true, thisWeek[0])
        assertEquals(false, thisWeek[1])
        assertEquals(true, thisWeek[2])
        assertNull(thisWeek[3])
        assertTrue(grid.first().all { it == false })
    }
}
