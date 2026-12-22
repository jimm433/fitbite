package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FriendSortOldestTest {
    @Test fun oldestFirst() {
        val a = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, friendSinceDay = 50L)
        val b = FriendStatus("b", "小美", "KAKA", 1, 0, null, null, friendSinceDay = 10L)
        val c = FriendStatus("c", "阿華", "KAKA", 1, 0, null, null)
        assertEquals(listOf("b", "a", "c"), FriendSort.OLDEST.apply(listOf(c, a, b), 100L).map { it.uid })
    }
}
