package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatMonthLineTest {
    private fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day).toEpochDay()

    @Test fun lines() {
        assertEquals("新年快樂！今年也一起慢慢來 🎊", ChatQuickLines.monthLine(d(2027, 1, 1)))
        assertEquals("新的一個月，一起加油 ✨", ChatQuickLines.monthLine(d(2027, 2, 1)))
        assertNull(ChatQuickLines.monthLine(d(2027, 2, 2)))
    }
}
