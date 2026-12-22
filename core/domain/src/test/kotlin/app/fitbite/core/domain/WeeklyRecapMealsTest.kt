package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyRecapMealsTest {
    @Test
    fun mentionsThreeMealDaysOnlyWhenAny() {
        assertTrue(WeeklyRecap.message(5, 0, 0, threeMealDays = 3).contains("三餐都記錄的有 3 天"))
        assertFalse(WeeklyRecap.message(5, 0, 0).contains("三餐"))
    }
}
