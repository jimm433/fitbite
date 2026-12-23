package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MutualCareTest {
    private val t = 20000L

    @Test fun line() {
        assertNull(MutualCare.line(setOf(t), setOf(t - 1), t))
        assertEquals("💞 這 7 天你們有 2 天互相關心", MutualCare.line(setOf(t, t - 3, t - 9), setOf(t, t - 3, t - 9), t))
        val week = ((t - 6)..t).toSet()
        assertEquals("💞 這 7 天你們每天都互相關心", MutualCare.line(week, week, t))
    }
}
