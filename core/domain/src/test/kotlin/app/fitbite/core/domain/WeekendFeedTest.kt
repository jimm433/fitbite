package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekendFeedTest {
    private val today = 1L + 7 * 3000
    private val a = FriendStatus("a", "A", "KAKA", 1, 1, today, null)

    @Test fun showsOnlyWhenNotReturned() {
        val line = "祝你週末愉快 🎉 也回祝一聲吧"
        assertTrue(FriendFeed.today(listOf(a), today, weekendWishesToReturn = setOf("a")).any { it.text == line })
        assertFalse(FriendFeed.today(listOf(a), today).any { it.text == line })
    }
}
