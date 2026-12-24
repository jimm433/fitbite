package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunchNapBadgeTest {
    @Test fun badgesAndLines() {
        val stats = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
            lunchNapsSent = 5, lunchNapsReceived = 4)
        val badges = Achievements.evaluate(stats)
        assertTrue(badges.first { it.id == "lunch_nap_5" }.unlocked)
        assertEquals(4, badges.first { it.id == "lunch_nap_recv_5" }.current)
        assertEquals("😴 今天有 2 位好友揪你午休一下", CareHint.lunchNapLine(2))
        assertNull(CareHint.lunchNapLine(0))
        assertEquals("📨 對方最近揪你午休 2 次 😴",
            FriendMemories.lunchNapsReceived(List(2) { FriendInteraction.LUNCH_NAP }))
    }
}
