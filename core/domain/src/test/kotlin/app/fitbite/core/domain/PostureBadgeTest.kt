package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PostureBadgeTest {
    @Test fun badgesAndLines() {
        val stats = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
            posturesSent = 5, posturesReceived = 1)
        val badges = Achievements.evaluate(stats)
        assertTrue(badges.first { it.id == "posture_5" }.unlocked)
        assertEquals(1, badges.first { it.id == "posture_recv_5" }.current)
        assertEquals("🪑 今天有 1 位好友提醒你坐正、放鬆肩膀", CareHint.postureLine(1))
        assertNull(CareHint.postureLine(0))
        assertEquals("📨 對方最近提醒你坐正 3 次 🪑",
            FriendMemories.posturesReceived(List(3) { FriendInteraction.POSTURE }))
    }
}
