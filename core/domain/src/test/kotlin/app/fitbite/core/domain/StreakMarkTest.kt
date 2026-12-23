package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StreakMarkTest {
    @Test fun threeDays_showsFire() {
        assertEquals(" 🔥", CareHint.streakMark(3))
        assertEquals("", CareHint.streakMark(2))
    }
}
