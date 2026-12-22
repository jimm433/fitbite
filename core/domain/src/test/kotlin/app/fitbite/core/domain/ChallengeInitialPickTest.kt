package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChallengeInitialPickTest {
    private fun f(uid: String, paused: Boolean = false) = FriendStatus(uid, uid, "KAKA", 1, 0, null, null, paused = paused)

    @Test fun fromFriendCardPicksOnlyThatFriend() {
        assertEquals(setOf("b"), Challenge.initialPick(listOf(f("a"), f("b")), only = "b"))
    }

    @Test fun defaultPicksActiveFriendsWhenFew() {
        assertEquals(setOf("a"), Challenge.initialPick(listOf(f("a"), f("b", paused = true))))
        assertEquals(emptySet<String>(), Challenge.initialPick((1..10).map { f("u$it") }))
    }
}
