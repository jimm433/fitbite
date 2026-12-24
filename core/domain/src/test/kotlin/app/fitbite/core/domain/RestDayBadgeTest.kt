package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RestDayBadgeTest {
    @Test fun badgesAndLines() {
        val stats = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
            restDaysSent = 5, restDaysReceived = 2)
        val badges = Achievements.evaluate(stats)
        assertTrue(badges.first { it.id == "rest_day_5" }.unlocked)
        assertEquals(2, badges.first { it.id == "rest_day_recv_5" }.current)
        assertEquals("🛋️ 今天有 1 位好友提醒你好好放鬆", CareHint.restDayLine(1))
        assertNull(CareHint.restDayLine(0))
        assertEquals("📨 對方最近提醒你好好放鬆 2 次 🛋️",
            FriendMemories.restDaysReceived(listOf(FriendInteraction.REST_DAY, FriendInteraction.REST_DAY)))
        assertNull(FriendMemories.restDaysReceived(listOf(FriendInteraction.REST_DAY)))
    }
}
