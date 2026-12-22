package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodInteractionTest {
    private val today = 100L
    private fun friend(mood: Mood?) = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, mood = mood?.name, moodDay = today)

    @Test
    fun greatMoodSuggestsHappyToo() {
        assertTrue(FriendInteraction.HAPPY_TOO in FriendInteraction.suggestedFor(friend(Mood.GREAT), today))
        assertFalse(FriendInteraction.HAPPY_TOO in FriendInteraction.suggestedFor(friend(Mood.OK), today))
    }

    @Test
    fun hungrySuggestsEatWell() {
        assertTrue(FriendInteraction.EAT_WELL in FriendInteraction.suggestedFor(friend(Mood.HUNGRY), today))
        assertFalse(FriendInteraction.EAT_WELL in FriendInteraction.suggestedFor(friend(Mood.HUNGRY).copy(paused = true), today))
    }

    @Test
    fun noDietPressure() {
        val banned = listOf("忍", "少吃", "熱量", "瘦")
        assertFalse(banned.any { it in FriendInteraction.EAT_WELL.message })
    }
}
