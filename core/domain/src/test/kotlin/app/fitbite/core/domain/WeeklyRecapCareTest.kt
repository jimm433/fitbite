package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyRecapCareTest {
    @Test
    fun mentionsCareDaysFromFive() {
        assertTrue(WeeklyRecap.message(3, 0, 0, careDays = 5).contains("這週有 5 天都有關心好友 💌"))
        assertFalse(WeeklyRecap.message(3, 0, 0, careDays = 4).contains("關心好友"))
    }
}
