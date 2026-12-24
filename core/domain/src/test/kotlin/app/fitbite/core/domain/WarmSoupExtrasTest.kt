package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WarmSoupExtrasTest {
    @Test fun badgesCardAndMemory() {
        val s = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, warmSoupsSent = 5, warmSoupsReceived = 5)
        val b = Achievements.evaluate(s)
        assertTrue(b.first { it.id == "warm_soup_5" }.unlocked)
        assertTrue(b.first { it.id == "warm_soup_recv_5" }.unlocked)
        assertEquals("🍲 今天有 2 位好友提醒你喝碗熱湯", CareHint.warmSoupLine(2))
        assertNull(CareHint.warmSoupLine(0))
        assertEquals("📨 對方最近提醒你喝熱湯 2 次 🍲", FriendMemories.warmSoupsReceived(listOf(FriendInteraction.WARM_SOUP, FriendInteraction.WARM_SOUP)))
    }
}
