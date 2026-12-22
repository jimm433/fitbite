package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FriendGroupsAllLoggedTest {
    private fun f(uid: String, last: Long?, paused: Boolean = false) =
        FriendStatus(uid, uid, "KAKA", 1, 0, last, null, paused = paused)

    @Test fun finds_groups_where_everyone_logged() {
        val friends = listOf(f("a", 10), f("b", 10), f("c", 10), f("d", 9), f("e", 10, paused = true))
        val groups = mapOf("a" to "同事", "b" to "同事", "c" to "家人", "d" to "家人", "e" to "同事")
        assertEquals(listOf("同事"), FriendGroups.allLoggedGroups(friends, groups, 10))
    }

    @Test fun needs_at_least_two() {
        assertEquals(emptyList<String>(), FriendGroups.allLoggedGroups(listOf(f("a", 10)), mapOf("a" to "家人"), 10))
    }
}
