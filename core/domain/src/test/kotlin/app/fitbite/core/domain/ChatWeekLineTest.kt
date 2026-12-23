package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatWeekLineTest {
    private fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day).toEpochDay()

    @Test fun fridayEvening() {
        assertEquals("這週辛苦了 🙌", ChatQuickLines.weekLine(d(2026, 12, 25), 18))
        assertNull(ChatQuickLines.weekLine(d(2026, 12, 25), 10))
    }

    @Test fun weekendDaytime() {
        assertEquals("週末愉快，好好休息 🌿", ChatQuickLines.weekLine(d(2026, 12, 26), 10))
        assertEquals("週末愉快，好好休息 🌿", ChatQuickLines.weekLine(d(2026, 12, 27), 15))
        assertNull(ChatQuickLines.weekLine(d(2026, 12, 27), 22))
        assertNull(ChatQuickLines.weekLine(d(2026, 12, 23), 15))
    }
}
