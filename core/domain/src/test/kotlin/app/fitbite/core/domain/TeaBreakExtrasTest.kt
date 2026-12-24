package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaBreakExtrasTest {
    @Test fun badgesCardAndMemory() {
        val s = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, teaBreaksSent = 5, teaBreaksReceived = 5)
        val b = Achievements.evaluate(s)
        assertTrue(b.first { it.id == "tea_break_5" }.unlocked)
        assertTrue(b.first { it.id == "tea_break_recv_5" }.unlocked)
        assertEquals("🍵 今天有 2 位好友揪你喝杯茶", CareHint.teaBreakLine(2))
        assertNull(CareHint.teaBreakLine(0))
        assertEquals("📨 對方最近揪你喝茶 2 次 🍵", FriendMemories.teaBreaksReceived(listOf(FriendInteraction.TEA_BREAK, FriendInteraction.TEA_BREAK)))
    }
}
