package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlowEatExtrasTest {
    @Test fun badgesLineMemory() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, slowEatsSent = 5, slowEatsReceived = 5),
        )
        assertTrue(b.first { it.id == "slow_eat_5" }.unlocked)
        assertTrue(b.first { it.id == "slow_eat_recv_5" }.unlocked)
        assertEquals("🐢 今天有 2 位好友提醒你慢慢吃", CareHint.slowEatLine(2))
        assertEquals("📨 對方最近提醒你慢慢吃 2 次 🐢", FriendMemories.slowEatsReceived(List(2) { FriendInteraction.SLOW_EAT }))
    }
}
