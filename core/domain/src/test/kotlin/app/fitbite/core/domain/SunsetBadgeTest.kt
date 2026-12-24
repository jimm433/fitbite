package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SunsetBadgeTest {
    @Test fun badgesAndLines() {
        val stats = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
            sunsetsSent = 5, sunsetsReceived = 1)
        val badges = Achievements.evaluate(stats)
        assertTrue(badges.first { it.id == "sunset_5" }.unlocked)
        assertEquals(1, badges.first { it.id == "sunset_recv_5" }.current)
        assertEquals("🌇 今天有 1 位好友揪你看看夕陽", CareHint.sunsetLine(1))
        assertNull(CareHint.sunsetLine(0))
        assertEquals("📨 對方最近揪你看夕陽 3 次 🌇",
            FriendMemories.sunsetsReceived(List(3) { FriendInteraction.SUNSET }))
    }
}
