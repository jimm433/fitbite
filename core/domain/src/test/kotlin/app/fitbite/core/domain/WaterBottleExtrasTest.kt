package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterBottleExtrasTest {
    @Test fun badgesCardAndMemory() {
        val s = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, waterBottlesSent = 5, waterBottlesReceived = 5)
        val b = Achievements.evaluate(s)
        assertTrue(b.first { it.id == "water_bottle_5" }.unlocked)
        assertTrue(b.first { it.id == "water_bottle_recv_5" }.unlocked)
        assertEquals("🫗 今天有 2 位好友提醒你帶水壺", CareHint.waterBottleLine(2))
        assertNull(CareHint.waterBottleLine(0))
        assertEquals("📨 對方最近提醒你帶水壺 2 次 🫗", FriendMemories.waterBottlesReceived(listOf(FriendInteraction.WATER_BOTTLE, FriendInteraction.WATER_BOTTLE)))
    }
}
