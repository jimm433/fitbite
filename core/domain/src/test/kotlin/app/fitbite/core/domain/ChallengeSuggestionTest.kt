package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChallengeSuggestionTest {
    private val today = 100L
    private fun f(uid: String, logged: Long?, water: Long?) = FriendStatus(uid, uid, "KAKA", 1, 0, logged, water)

    @Test
    fun noFriendsSuggestsLog() {
        assertEquals(Challenge.Type.LOG, ChallengeSuggestion.of(emptyList(), today).type)
    }

    @Test
    fun quietFriendsSuggestLog() {
        val list = listOf(f("a", 90, today), f("b", today, today))
        assertEquals(Challenge.Type.LOG, ChallengeSuggestion.of(list, today).type)
    }

    @Test
    fun dryFriendsSuggestWater() {
        val list = listOf(f("a", today, null), f("b", today - 1, 90), f("c", today, today))
        assertEquals(Challenge.Type.WATER, ChallengeSuggestion.of(list, today).type)
    }

    @Test
    fun goodFriendsSuggestBreakfast() {
        val list = listOf(f("a", today, today), f("b", today - 1, today - 1))
        assertEquals(Challenge.Type.BREAKFAST, ChallengeSuggestion.of(list, today).type)
    }

    @Test
    fun pausedFriendsIgnored() {
        val list = listOf(f("a", 1, null).copy(paused = true))
        assertEquals(Challenge.Type.LOG, ChallengeSuggestion.of(list, today).type)
    }
}
