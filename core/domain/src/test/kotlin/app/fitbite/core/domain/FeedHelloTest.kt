package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedHelloTest {
    private val today = 100L
    private fun friend(logged: Long?) = FriendStatus("a", "阿明", "KAKA", 1, 1, logged, null)
    private val hello = "今天有記錄，你們好一陣子沒互動了，打聲招呼吧 👋"

    @Test fun loggedTodayAfterLongGapShowsHello() {
        val feed = FriendFeed.today(listOf(friend(today)), today, lastInteractions = mapOf("a" to 90L))
        assertTrue(feed.any { it.text == hello })
    }

    @Test fun recentOrNotLoggedShowsNothing() {
        assertFalse(FriendFeed.today(listOf(friend(today)), today, lastInteractions = mapOf("a" to 99L)).any { it.text == hello })
        assertFalse(FriendFeed.today(listOf(friend(today - 1)), today, lastInteractions = mapOf("a" to 90L)).any { it.text == hello })
    }
}
