package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YearEndLineTest {
    private fun day(m: Int, d: Int) = LocalDate.of(2026, m, d).toEpochDay()

    @Test fun onlyLateDecember() {
        assertEquals("🎆 一年快結束了，你和好友互相打氣了 5 次，謝謝彼此陪伴", CareHint.yearEndLine(day(12, 26), 3, 2))
        assertEquals("🎆 一年快結束了，你和好友互相打氣了 1 次，謝謝彼此陪伴", CareHint.yearEndLine(day(12, 31), 0, 1))
        assertNull(CareHint.yearEndLine(day(12, 25), 3, 2))
        assertNull(CareHint.yearEndLine(day(12, 28), 0, 0))
    }
}
