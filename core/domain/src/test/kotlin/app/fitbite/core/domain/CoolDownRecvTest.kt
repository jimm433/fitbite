package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoolDownRecvTest {
    @Test fun linesAndBadge() {
        assertNull(CareHint.coolDownLine(0))
        assertEquals("🧊 今天有 2 位好友提醒你天熱多喝水", CareHint.coolDownLine(2))
        assertNull(FriendMemories.coolDownsReceived(listOf(FriendInteraction.COOL_DOWN)))
        assertEquals("📨 對方最近提醒你消暑 2 次 🧊", FriendMemories.coolDownsReceived(listOf(FriendInteraction.COOL_DOWN, FriendInteraction.COOL_DOWN)))
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, coolDownsReceived = 5),
        )
        assertTrue(b.first { it.id == "cool_down_recv_5" }.unlocked)
    }
}
