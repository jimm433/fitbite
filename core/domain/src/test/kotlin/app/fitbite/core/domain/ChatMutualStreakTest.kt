package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMutualStreakTest {
    @Test fun streakReplacesWeekLine() {
        val lines = ChatQuickLines.forFriend(null, 20000, 15, mutualDays = 4, mutualStreak = 4)
        assertTrue("我們已經連續 4 天互相關心了 🔥 明天也要喔" in lines)
        assertFalse("這週我們常常互相關心耶 💞 謝謝你" in lines)
    }

    @Test fun shortStreak_keepsWeekLine() {
        val lines = ChatQuickLines.forFriend(null, 20000, 15, mutualDays = 3, mutualStreak = 2)
        assertTrue("這週我們常常互相關心耶 💞 謝謝你" in lines)
    }
}
