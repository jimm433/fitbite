package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendSquadTest {
    private val today = 20_000L

    private fun f(uid: String, logged: Boolean, streak: Int = 1, water: Boolean = false, paused: Boolean = false) =
        FriendStatus(
            uid = uid, name = uid, mascot = "KAKA", petLevel = 1, streak = streak,
            lastLoggedDay = if (logged) today else today - 2,
            waterDoneDay = if (water) today else null,
            paused = paused,
        )

    @Test
    fun countsOnlySharingFriends() {
        val s = FriendSquad.of(listOf(f("a", true, water = true), f("b", false), f("c", true, paused = true)), today)
        assertEquals(2, s.sharing)
        assertEquals(1, s.logged)
        assertEquals(1, s.water)
        assertEquals(listOf("b"), s.notLoggedUids)
        assertEquals(listOf("b"), s.notWaterUids)
        assertFalse(s.allLogged)
        assertEquals("今天 1 / 2 位好友記錄了", s.headline())
    }

    @Test
    fun allLoggedHeadline() {
        val s = FriendSquad.of(listOf(f("a", true), f("b", true)), today)
        assertTrue(s.allLogged)
        assertEquals("全員到齊！今天大家都記錄了", s.headline())
    }

    @Test
    fun milestonesNeedLoggedToday() {
        val s = FriendSquad.of(listOf(f("a", true, streak = 30), f("b", false, streak = 7), f("c", true, streak = 8)), today)
        assertEquals(mapOf("a" to 30), s.milestones)
    }

    @Test
    fun emptySquad() {
        val s = FriendSquad.of(emptyList(), today)
        assertFalse(s.allLogged)
        assertEquals("好友都在休息中", s.headline())
    }
}
