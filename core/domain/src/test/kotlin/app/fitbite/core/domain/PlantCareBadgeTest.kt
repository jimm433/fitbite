package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlantCareBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(plantCaresSent = 5)).first { it.id == "plant_care_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(plantCaresReceived = 2)).first { it.id == "plant_care_recv_5" }.current)
        assertEquals("🪴 今天有 2 位好友揪你幫植物澆水", CareHint.plantCareLine(2))
        assertNull(CareHint.plantCareLine(0))
        assertEquals("📨 對方最近揪你幫植物澆水 2 次 🪴", FriendMemories.plantCaresReceived(listOf(FriendInteraction.PLANT_CARE, FriendInteraction.PLANT_CARE)))
        assertNull(FriendMemories.plantCaresReceived(listOf(FriendInteraction.PLANT_CARE)))
    }
}
