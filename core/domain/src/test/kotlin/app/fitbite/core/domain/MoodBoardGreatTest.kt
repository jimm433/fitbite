package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MoodBoardGreatTest {
    private val t = 20000L
    private fun f(uid: String, mood: String) = FriendStatus(uid, uid, "KAKA", 1, 1, t, null, mood = mood, moodDay = t)

    @Test fun allGreat() {
        assertEquals("今天大家的心情：😄×2，大家都很開心 ✨", Mood.boardLine(listOf(f("a", "GREAT"), f("b", "GREAT")), t))
        assertEquals("今天大家的心情：😄×1 🙂×1", Mood.boardLine(listOf(f("a", "GREAT"), f("b", "OK")), t))
    }
}
