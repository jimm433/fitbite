package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StreakRankingTest {
    private val today = 20_000L

    private fun s(uid: String, streak: Int, last: Long? = today, paused: Boolean = false) =
        FriendStatus(uid, uid, "KAKA", 1, streak, last, null, paused)

    @Test
    fun ranksWithTiesAndBrokenStreaks() {
        val r = StreakRanking.of(
            me = s("me", 5),
            friends = listOf(s("a", 9), s("b", 5, last = today - 1), s("c", 30, last = today - 3), s("d", 50, paused = true)),
            today = today,
        )
        assertEquals(listOf("a", "b", "me", "c"), r.map { it.uid })
        assertEquals(listOf(1, 2, 2, 4), r.map { it.rank })
        assertEquals(listOf(9, 5, 5, 0), r.map { it.streak })
        assertEquals(true, r[2].isMe)
    }
}
