package app.fitbite.core.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class FeedGreatTest {
    private val t = 20000L

    @Test fun greatReminder() {
        val f = FriendStatus("a", "A", "KAKA", 1, 1, t, null, mood = "GREAT", moodDay = t)
        assertTrue(FriendFeed.today(listOf(f), t, happySent = emptySet()).any { it.text.endsWith("，一起開心一下吧 😄") })
        assertTrue(FriendFeed.today(listOf(f), t, happySent = setOf("a")).none { it.text.contains("一起開心") })
        assertTrue(FriendFeed.today(listOf(f), t, myMood = Mood.GREAT, happySent = emptySet()).none { it.text.contains("一起開心一下") })
    }
}
