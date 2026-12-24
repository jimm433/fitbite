package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallFamilyBadgeTest {
    @Test fun badgesAndLines() {
        val stats = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
            familyCallsSent = 5, familyCallsReceived = 3)
        val badges = Achievements.evaluate(stats)
        assertTrue(badges.first { it.id == "call_family_5" }.unlocked)
        assertEquals(3, badges.first { it.id == "call_family_recv_5" }.current)
        assertEquals("📞 今天有 1 位好友提醒你打給家人", CareHint.callFamilyLine(1))
        assertNull(CareHint.callFamilyLine(0))
        assertEquals("📨 對方最近提醒你打給家人 2 次 📞",
            FriendMemories.familyCallsReceived(List(2) { FriendInteraction.CALL_FAMILY }))
    }
}
