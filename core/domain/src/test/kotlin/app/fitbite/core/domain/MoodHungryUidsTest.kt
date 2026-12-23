package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MoodHungryUidsTest {
    private val t = 20000L
    private fun f(uid: String, mood: String?, paused: Boolean = false) =
        FriendStatus(uid, uid, "KAKA", 1, 1, t, null, mood = mood, moodDay = t, paused = paused)

    @Test fun hungry() {
        assertEquals(listOf("a"), Mood.hungryUids(listOf(f("a", "HUNGRY"), f("b", "OK"), f("c", "HUNGRY", paused = true)), t))
    }
}
