package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FriendGroupsTodayTest {
    private fun f(uid: String, last: Long?, paused: Boolean = false) =
        FriendStatus(uid, uid, "KAKA", 1, 0, last, null, paused = paused)

    @Test fun counts_logged_excluding_paused() {
        val list = listOf(f("a", 10), f("b", 9), f("c", 10, paused = true))
        assertEquals("家人今天 1/2 位記錄了", FriendGroups.todayLine(list, 10, "家人"))
    }

    @Test fun all_logged() {
        assertEquals("同事今天全員都記錄了 🎉", FriendGroups.todayLine(listOf(f("a", 10)), 10, "同事"))
    }

    @Test fun no_line_for_all_or_empty() {
        assertNull(FriendGroups.todayLine(listOf(f("a", 10)), 10, FriendGroups.ALL))
        assertNull(FriendGroups.todayLine(listOf(f("a", 10, paused = true)), 10, "家人"))
    }
}
