package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PicnicExtrasTest {
    @Test fun badgesLineMemory() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, picnicsSent = 3, picnicsReceived = 3),
        )
        assertTrue(b.first { it.id == "picnic_3" }.unlocked)
        assertTrue(b.first { it.id == "picnic_recv_3" }.unlocked)
        assertEquals("🧺 今天有 2 位好友揪你去野餐", CareHint.picnicLine(2))
        assertEquals("📨 對方最近揪你去野餐 2 次 🧺", FriendMemories.picnicsReceived(List(2) { FriendInteraction.PICNIC }))
    }
}
