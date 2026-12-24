package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrunchExtrasTest {
    @Test fun badgesLineMemory() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, brunchesSent = 3, brunchesReceived = 3),
        )
        assertTrue(b.first { it.id == "brunch_3" }.unlocked)
        assertTrue(b.first { it.id == "brunch_recv_3" }.unlocked)
        assertEquals("🥞 今天有 1 位好友揪你吃早午餐", CareHint.brunchLine(1))
        assertEquals("📨 對方最近揪你吃早午餐 2 次 🥞", FriendMemories.brunchesReceived(List(2) { FriendInteraction.BRUNCH }))
    }
}
