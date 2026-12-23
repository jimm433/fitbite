package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatYearEndLineTest {
    private fun d(m: Int, day: Int) = java.time.LocalDate.of(2026, m, day).toEpochDay()

    @Test fun yearEndThanks() {
        assertEquals("謝謝你今年的陪伴 🙏", ChatQuickLines.monthLine(d(12, 26)))
        assertEquals("謝謝你今年的陪伴 🙏", ChatQuickLines.monthLine(d(12, 30)))
        assertEquals("聖誕快樂 🎄", ChatQuickLines.monthLine(d(12, 25)))
        assertEquals("今年辛苦了，明年也一起加油 🎆", ChatQuickLines.monthLine(d(12, 31)))
        assertEquals(null, ChatQuickLines.monthLine(d(11, 28)))
    }
}
