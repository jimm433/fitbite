package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodTest {
    private val today = 20_000L

    private fun s(mood: String?, day: Long?, paused: Boolean = false) =
        FriendStatus("a", "阿明", "KAKA", 1, 0, today, null, paused, mood, day)

    @Test
    fun moodOnlyCountsToday() {
        assertEquals(Mood.GREAT, s("GREAT", today).moodOn(today))
        assertNull(s("GREAT", today - 1).moodOn(today))
        assertNull(s("GREAT", today, paused = true).moodOn(today))
        assertEquals("今天記錄了 · 心情 😄 很棒", s("GREAT", today).summary(today))
    }

    @Test
    fun suggestsHugWhenTiredOrStressed() {
        assertTrue(FriendInteraction.HUG in FriendInteraction.suggestedFor(s("TIRED", today), today))
        assertFalse(FriendInteraction.HUG in FriendInteraction.suggestedFor(s("GREAT", today), today))
    }
}
