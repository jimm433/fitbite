package app.fitbite.core.domain

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class FeedHugTest {
    private val today = 20000L
    private val tired = FriendStatus("t", "T", "KAKA", 1, 0, null, null, mood = "TIRED", moodDay = today)
    private val great = FriendStatus("g", "G", "KAKA", 1, 0, null, null, mood = "GREAT", moodDay = today)

    private fun texts(hugged: Set<String>?) =
        FriendFeed.today(listOf(tired, great), today, hugged = hugged).map { it.text }

    @Test fun suggestsHugUntilSent() {
        assertTrue(texts(emptySet()).any { it.endsWith("送個抱抱吧 🤗") && it.contains("有點累") })
        assertFalse(texts(setOf("t")).any { it.contains("抱抱") })
        assertFalse(texts(null).any { it.contains("抱抱") })
    }

    @Test fun onlyTiredOrStressed() {
        assertFalse(texts(emptySet()).any { it.contains("開心") && it.contains("抱抱") })
        assertTrue(texts(emptySet()).count { it.contains("抱抱") } == 1)
    }
}
