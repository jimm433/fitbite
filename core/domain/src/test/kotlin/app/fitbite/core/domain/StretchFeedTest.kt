package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StretchFeedTest {
    private val today = 1L + 7 * 3000
    private val a = FriendStatus("a", "A", "KAKA", 1, 1, today, null)

    @Test fun showsOnlyWhenNotReturned() {
        val line = "揪你起來動一動 🙆 回一聲好吧"
        assertTrue(FriendFeed.today(listOf(a), today, stretchesToAnswer = setOf("a")).any { it.text == line })
        assertFalse(FriendFeed.today(listOf(a), today).any { it.text == line })
    }
}
