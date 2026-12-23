package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomeBackFeedTest {
    private val today = 100L

    @Test fun welcomedBackFriendGetsHighlightedLine() {
        val f = FriendStatus("u1", "小美", "KAKA", 1, 1, today, null)
        val feed = FriendFeed.today(listOf(f), today, welcomedBack = setOf("u1"))
        assertTrue(feed.first().text.contains("歡迎回來"))
        assertTrue(feed.first().highlight)
    }

    @Test fun noLineWithoutWelcomeBackOrWhenPaused() {
        val f = FriendStatus("u1", "小美", "KAKA", 1, 1, today, null)
        assertFalse(FriendFeed.today(listOf(f), today).any { it.text.contains("歡迎回來") })
        val paused = f.copy(paused = true)
        assertFalse(FriendFeed.today(listOf(paused), today, welcomedBack = setOf("u1")).any { it.text.contains("歡迎回來") })
    }
}
