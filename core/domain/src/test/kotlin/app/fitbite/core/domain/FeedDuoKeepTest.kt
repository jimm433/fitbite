package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedDuoKeepTest {
    private val f = FriendStatus("a", "阿明", "KAKA", 1, 5, 10L, null)
    private val line = "今天記錄了，你也記一下，你們就一起記錄 5 天了 🔥"

    @Test fun showsWhenOnlyFriendLogged() {
        val feed = FriendFeed.today(listOf(f), 10L, duoStreaks = mapOf("a" to 4), iLoggedToday = false)
        assertTrue(feed.any { it.text == line })
    }

    @Test fun hiddenWhenILogged() {
        val feed = FriendFeed.today(listOf(f), 10L, duoStreaks = mapOf("a" to 4), iLoggedToday = true)
        assertFalse(feed.any { it.text == line })
    }

    @Test fun hiddenWhenShortStreak() {
        val feed = FriendFeed.today(listOf(f), 10L, duoStreaks = mapOf("a" to 2), iLoggedToday = false)
        assertFalse(feed.any { it.text.contains("一起記錄 3 天") })
    }
}
