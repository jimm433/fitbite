package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendFeedTest {
    private val today = 20_000L

    @Test
    fun buildsItemsAndPutsMilestonesFirst() {
        val a = FriendStatus("a", "阿明", "KAKA", 1, 3, today, today)
        val b = FriendStatus("b", "小美", "CAT", 1, 30, today, null, mood = "GREAT", moodDay = today, meals = listOf("沙拉"), mealsDay = today)
        val c = FriendStatus("c", "阿華", "KAKA", 1, 30, today, today, paused = true)
        val feed = FriendFeed.today(listOf(a, b, c), today)
        assertEquals("連續記錄 30 天了 🎉", feed.first().text)
        assertTrue(feed.none { it.uid == "c" })
        assertEquals(setOf("今天有記錄 ✓", "喝水達標了 💧"), feed.filter { it.uid == "a" }.map { it.text }.toSet())
        assertTrue(feed.any { it.uid == "b" && it.text == "今天吃了：沙拉" })
    }
}
