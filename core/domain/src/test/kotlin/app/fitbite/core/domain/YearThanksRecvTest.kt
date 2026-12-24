package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YearThanksRecvTest {
    @Test fun badgeAndMemory() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, yearThanksReceived = 3),
        )
        assertTrue(b.first { it.id == "year_thanks_recv_3" }.unlocked)
        assertEquals("📨 對方謝謝你今年的陪伴 🙏", FriendMemories.yearThanksReceived(listOf(FriendInteraction.YEAR_THANKS)))
        assertNull(FriendMemories.yearThanksReceived(listOf(FriendInteraction.QUEST_CLAP)))
    }
}
