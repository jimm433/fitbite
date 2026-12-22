package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FriendGroupsTest {
    private fun f(uid: String) = FriendStatus(uid, uid, "KAKA", 1, 0, null, null)

    @Test fun options() {
        assertEquals(emptyList<String>(), FriendGroups.filterOptions(emptyMap()))
        assertEquals(listOf("全部", "家人", "同事"), FriendGroups.filterOptions(mapOf("a" to "同事", "b" to "家人")))
    }

    @Test fun filter() {
        val list = listOf(f("a"), f("b"), f("c"))
        val groups = mapOf("a" to "家人", "c" to "家人", "b" to "同事")
        assertEquals(listOf("a", "c"), FriendGroups.filter(list, groups, "家人").map { it.uid })
        assertEquals(3, FriendGroups.filter(list, groups, "全部").size)
        assertEquals(3, FriendGroups.filter(list, groups, null).size)
    }
}
