package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TidyUpBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(tidyUpsSent = 5)).first { it.id == "tidy_up_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(tidyUpsReceived = 2)).first { it.id == "tidy_up_recv_5" }.current)
        assertEquals("🧹 今天有 2 位好友揪你整理一下", CareHint.tidyUpLine(2))
        assertNull(CareHint.tidyUpLine(0))
        assertEquals("📨 對方最近揪你整理一下 2 次 🧹", FriendMemories.tidyUpsReceived(listOf(FriendInteraction.TIDY_UP, FriendInteraction.TIDY_UP)))
        assertNull(FriendMemories.tidyUpsReceived(listOf(FriendInteraction.TIDY_UP)))
    }
}
