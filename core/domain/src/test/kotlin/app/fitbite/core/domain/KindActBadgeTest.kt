package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KindActBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(kindActsSent = 5)).first { it.id == "kind_act_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(kindActsReceived = 2)).first { it.id == "kind_act_recv_5" }.current)
        assertEquals("💝 今天有 2 位好友約你做小善事", CareHint.kindActLine(2))
        assertNull(CareHint.kindActLine(0))
        assertEquals("📨 對方最近約你做小善事 2 次 💝", FriendMemories.kindActsReceived(listOf(FriendInteraction.KIND_ACT, FriendInteraction.KIND_ACT)))
        assertNull(FriendMemories.kindActsReceived(listOf(FriendInteraction.KIND_ACT)))
    }
}
