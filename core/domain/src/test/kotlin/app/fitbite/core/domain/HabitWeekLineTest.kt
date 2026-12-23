package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HabitWeekLineTest {
    @Test fun line() {
        assertEquals("🌱 這週你揪好友一起做好習慣 3 次", CareHint.habitWeekLine(3))
        assertNull(CareHint.habitWeekLine(0))
    }

    @Test fun mondayStart() {
        val monday = 4L + 7 * 3000
        assertEquals(monday, CareHint.weekStart(monday))
        assertEquals(monday, CareHint.weekStart(monday + 6))
        assertEquals(monday + 7, CareHint.weekStart(monday + 7))
    }
}
