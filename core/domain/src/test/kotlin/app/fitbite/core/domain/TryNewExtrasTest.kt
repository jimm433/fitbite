package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TryNewExtrasTest {
    @Test fun badgesLineMemory() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, tryNewSent = 3, tryNewReceived = 3),
        )
        assertTrue(b.first { it.id == "try_new_3" }.unlocked)
        assertTrue(b.first { it.id == "try_new_recv_3" }.unlocked)
        assertEquals("🥗 今天有 1 位好友揪你試新菜色", CareHint.tryNewLine(1))
        assertEquals("📨 對方最近揪你試新菜色 2 次 🥗", FriendMemories.tryNewReceived(List(2) { FriendInteraction.TRY_NEW }))
    }
}
