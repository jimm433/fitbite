package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekendPlanBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(weekendPlansSent = 5)).first { it.id == "weekend_plan_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(weekendPlansReceived = 2)).first { it.id == "weekend_plan_recv_5" }.current)
        assertEquals("🗓️ 今天有 2 位好友想聽你的週末計畫", CareHint.weekendPlanLine(2))
        assertNull(CareHint.weekendPlanLine(0))
        assertEquals("📨 對方最近找你聊週末計畫 2 次 🗓️", FriendMemories.weekendPlansReceived(listOf(FriendInteraction.WEEKEND_PLAN, FriendInteraction.WEEKEND_PLAN)))
        assertNull(FriendMemories.weekendPlansReceived(listOf(FriendInteraction.WEEKEND_PLAN)))
    }
}
