package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BadgeCheerTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, badgeCheersSent = n),
    ).first { it.id == "badge_cheer_3" }

    @Test fun unlocksAtThree() {
        assertFalse(badge(2).unlocked)
        assertTrue(badge(3).unlocked)
    }

    @Test fun replies() {
        assertEquals("謝謝你的恭喜，好開心 🏅", ChatQuickLines.thanksLine(listOf(FriendInteraction.CHEER, FriendInteraction.BADGE_CHEER)))
        assertEquals("耶，擊掌 🙌 一起繼續加油", ChatQuickLines.thanksLine(listOf(FriendInteraction.HIGH_FIVE)))
    }
}
