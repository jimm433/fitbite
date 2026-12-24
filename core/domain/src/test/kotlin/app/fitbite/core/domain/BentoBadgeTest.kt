package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BentoBadgeTest {
    @Test fun badgesAndLines() {
        val stats = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
            bentosSent = 5, bentosReceived = 3)
        val badges = Achievements.evaluate(stats)
        assertTrue(badges.first { it.id == "bento_5" }.unlocked)
        assertEquals(3, badges.first { it.id == "bento_recv_5" }.current)
        assertEquals("🍱 今天有 2 位好友約你明天一起帶便當", CareHint.bentoLine(2))
        assertNull(CareHint.bentoLine(0))
        assertEquals("📨 對方最近約你帶便當 2 次 🍱",
            FriendMemories.bentosReceived(listOf(FriendInteraction.BENTO, FriendInteraction.BENTO)))
    }
}
