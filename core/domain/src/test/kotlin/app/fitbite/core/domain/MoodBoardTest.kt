package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoodBoardTest {
    private val t = 20000L
    private fun f(uid: String, mood: String?, paused: Boolean = false) =
        FriendStatus(uid, uid, "KAKA", 1, 0, null, null, mood = mood, moodDay = t, paused = paused)

    @Test fun board() {
        val list = listOf(f("a", "TIRED"), f("b", "GREAT"), f("c", "GREAT"), f("d", null), f("e", "OK", paused = true))
        assertEquals("今天大家的心情：😄×2 😪×1", Mood.boardLine(list, t))
    }

    @Test fun needsTwo() {
        assertNull(Mood.boardLine(listOf(f("a", "TIRED"), f("b", null)), t))
    }
}

class MoodBoardCareTest {
    @org.junit.Test fun hasCare() {
        val t = 20000L
        fun f(m: String) = FriendStatus(m, m, "KAKA", 1, 0, null, null, mood = m, moodDay = t)
        org.junit.Assert.assertTrue(Mood.boardHasCare(listOf(f("GREAT"), f("STRESSED")), t))
        org.junit.Assert.assertFalse(Mood.boardHasCare(listOf(f("GREAT"), f("OK")), t))
    }
}
