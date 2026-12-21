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

    @Test
    fun suggestsMealLikeOnlyWhenMealsSharedToday() {
        val shared = s(null, null).copy(meals = listOf("雞胸便當"), mealsDay = today)
        assertTrue(FriendInteraction.MEAL_LIKE in FriendInteraction.suggestedFor(shared, today))
        val old = shared.copy(mealsDay = today - 1)
        assertFalse(FriendInteraction.MEAL_LIKE in FriendInteraction.suggestedFor(old, today))
        assertFalse(FriendInteraction.MEAL_LIKE in FriendInteraction.suggestedFor(s(null, null), today))
    }

    @Test
    fun sameLine_onlyWhenBothMatch() {
        assertEquals(null, Mood.sameLine(null, null))
        assertEquals(null, Mood.sameLine(Mood.GREAT, Mood.OK))
        assertEquals(null, Mood.sameLine(Mood.GREAT, null))
        assertEquals("你們今天心情一樣：很棒 😄", Mood.sameLine(Mood.GREAT, Mood.GREAT))
        assertEquals("你們今天都有點累 😪，互相打打氣吧", Mood.sameLine(Mood.TIRED, Mood.TIRED))
    }
}
