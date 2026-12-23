package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatHolidayEveTest {
    private fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day).toEpochDay()

    @Test fun eve() {
        assertEquals("提前祝你聖誕快樂 🎄", ChatQuickLines.monthLine(d(2026, 12, 23)))
        assertEquals("提前祝你中秋快樂 🌕", ChatQuickLines.monthLine(d(2027, 9, 14)))
        assertEquals("謝謝你今年的陪伴 🙏", ChatQuickLines.monthLine(d(2026, 12, 30)))
        assertEquals("提前祝你新春快樂 🧧", ChatQuickLines.monthLine(d(2027, 2, 4)))
    }
}
