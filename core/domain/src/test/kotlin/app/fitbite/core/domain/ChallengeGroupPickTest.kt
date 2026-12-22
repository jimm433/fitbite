package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChallengeGroupPickTest {
    private fun f(uid: String, paused: Boolean = false) = FriendStatus(uid, uid, "KAKA", 1, 0, null, null, paused = paused)

    @Test fun group() {
        val list = listOf(f("a"), f("b"), f("c", paused = true))
        assertEquals(setOf("a"), Challenge.initialPick(list, group = setOf("a", "c")))
    }
}
