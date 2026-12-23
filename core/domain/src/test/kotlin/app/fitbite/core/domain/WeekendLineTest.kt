package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeekendLineTest {
    @Test fun line() {
        assertEquals("🎉 今天有 2 位好友祝你週末愉快", CareHint.weekendLine(2))
        assertNull(CareHint.weekendLine(0))
    }
}
