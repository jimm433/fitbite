package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapMutualTest {
    @Test fun threeDays_mentioned() {
        assertTrue(WeeklyRecap.message(3, 0, 0, mutualDays = 3).contains("有 3 天你和好友互相關心 💞"))
        assertFalse(WeeklyRecap.message(3, 0, 0, mutualDays = 2).contains("互相關心"))
    }
}
