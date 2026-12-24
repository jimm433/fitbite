package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuestsTogetherStreakTest {
    @Test fun streak() {
        assertNull(DailyQuests.togetherStreakLine(setOf(100L), 100))
        assertEquals("🤝 已經連續 3 天跟好友一起完成小任務", DailyQuests.togetherStreakLine(setOf(97L, 98L, 99L), 100))
        assertEquals("🤝 已經連續 2 天跟好友一起完成小任務", DailyQuests.togetherStreakLine(setOf(99L, 100L), 100))
    }
}
