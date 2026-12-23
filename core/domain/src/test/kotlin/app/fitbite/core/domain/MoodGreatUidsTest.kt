package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MoodGreatUidsTest {
    private val t = 20000L
    private fun f(uid: String, mood: String?, paused: Boolean = false) =
        FriendStatus(uid, uid, "KAKA", 1, 1, t, null, mood = mood, moodDay = t, paused = paused)

    @Test fun great() {
        assertEquals(listOf("a"), Mood.greatUids(listOf(f("a", "GREAT"), f("b", "OK"), f("c", "GREAT", paused = true), f("d", null)), t))
    }
}
