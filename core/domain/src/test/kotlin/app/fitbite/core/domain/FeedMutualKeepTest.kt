package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedMutualKeepTest {
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, 0L, null)
    private val line = "你們已經連續 2 天互相關心，今天也關心一下吧 💞"

    @Test fun twoDays_showsLine() {
        assertTrue(FriendFeed.today(listOf(f), 100, mutualStreaksToKeep = mapOf("a" to 2)).any { it.text == line })
    }

    @Test fun oneDay_noLine() {
        assertFalse(FriendFeed.today(listOf(f), 100, mutualStreaksToKeep = mapOf("a" to 1)).any { it.text.contains("連續") && it.text.contains("互相關心") })
    }
}

class FeedMutualMilestoneTest {
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, 0L, null)

    @Test fun sevenDays_highlighted() {
        val item = FriendFeed.today(listOf(f), 100, mutualStreaksToday = mapOf("a" to 7)).first { it.text == "你們連續互相關心 7 天了 💞" }
        assertTrue(item.highlight)
    }

    @Test fun sixDays_none() {
        assertFalse(FriendFeed.today(listOf(f), 100, mutualStreaksToday = mapOf("a" to 6)).any { it.text.startsWith("你們連續互相關心") })
    }
}
