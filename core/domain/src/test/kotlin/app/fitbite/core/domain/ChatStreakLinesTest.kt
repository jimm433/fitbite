package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatStreakLinesTest {
    private val today = 100L

    @Test fun milestoneLine() {
        val f = FriendStatus("u", "小美", "KAKA", 1, 7, today, null)
        assertTrue(ChatQuickLines.forFriend(f, today, 15).contains("連續記錄 7 天，好厲害 🎉"))
    }

    @Test fun nearMilestoneLine() {
        val f = FriendStatus("u", "小美", "KAKA", 1, 6, today - 1, null)
        assertTrue(ChatQuickLines.forFriend(f, today, 15).contains("再一天就連續 7 天了，加油 🔥"))
    }

    @Test fun nothingWhenPausedOrOrdinary() {
        val paused = FriendStatus("u", "小美", "KAKA", 1, 7, today, null, paused = true)
        assertFalse(ChatQuickLines.forFriend(paused, today, 15).any { it.contains("連續") })
        val plain = FriendStatus("u", "小美", "KAKA", 1, 5, today, null)
        assertFalse(ChatQuickLines.forFriend(plain, today, 15).any { it.contains("連續") })
    }
}
