package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NewWeekExtrasTest {
    @Test fun badgesAndLine() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, newWeeksSent = 4, newWeeksReceived = 4),
        )
        assertTrue(b.first { it.id == "new_week_4" }.unlocked)
        assertTrue(b.first { it.id == "new_week_recv_4" }.unlocked)
        assertEquals("🌱 今天有 1 位好友說新的一週一起慢慢來", CareHint.newWeekLine(1))
    }
}
