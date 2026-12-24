package app.fitbite.core.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiReplyBadgeTest {
    @Test fun unlocksAtTen() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, emojiRepliesSent = 10),
        )
        assertTrue(b.first { it.id == "emoji_reply_10" }.unlocked)
    }
}
