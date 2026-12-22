package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CareTodayTest {
    @Test fun line() {
        assertNull(CareToday.line(0))
        assertEquals("💌 今天送出 3 次關心", CareToday.line(3))
    }
}
