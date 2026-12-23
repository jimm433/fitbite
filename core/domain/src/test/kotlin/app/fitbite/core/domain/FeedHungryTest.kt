package app.fitbite.core.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class FeedHungryTest {
    private val t = 20000L

    @Test fun hungryReminder() {
        val f = FriendStatus("a", "A", "KAKA", 1, 1, t, null, mood = "HUNGRY", moodDay = t)
        assertTrue(FriendFeed.today(listOf(f), t, ateWellSent = emptySet()).any { it.text.endsWith("，提醒對方好好吃一餐吧 🍚") })
        assertTrue(FriendFeed.today(listOf(f), t, ateWellSent = setOf("a")).none { it.text.contains("好好吃一餐") })
        assertTrue(FriendFeed.today(listOf(f), t).none { it.text.contains("好好吃一餐") })
    }
}
