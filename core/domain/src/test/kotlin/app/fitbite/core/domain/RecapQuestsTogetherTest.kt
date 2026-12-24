package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapQuestsTogetherTest {
    @Test fun line() {
        assertTrue(WeeklyRecap.message(3, 0, 0, questsTogetherDays = 2).contains("有 2 天跟好友一起完成每日小任務 ✅"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("每日小任務"))
    }
}
