package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BedtimeStretchExtrasTest {
    @Test fun badgesCardAndMemory() {
        val s = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, bedtimeStretchesSent = 5, bedtimeStretchesReceived = 5)
        val b = Achievements.evaluate(s)
        assertTrue(b.first { it.id == "bedtime_stretch_5" }.unlocked)
        assertTrue(b.first { it.id == "bedtime_stretch_recv_5" }.unlocked)
        assertEquals("🧘 今天有 2 位好友揪你睡前拉拉筋", CareHint.bedtimeStretchLine(2))
        assertNull(CareHint.bedtimeStretchLine(0))
        assertEquals("📨 對方最近揪你睡前拉筋 2 次 🧘", FriendMemories.bedtimeStretchesReceived(listOf(FriendInteraction.BEDTIME_STRETCH, FriendInteraction.BEDTIME_STRETCH)))
    }
}
