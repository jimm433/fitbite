package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MissedSortTest {
    private fun f(uid: String, name: String) = FriendStatus(uid, name, "KAKA", 1, 0, null, null)

    @Test fun longestGapFirst() {
        val friends = listOf(f("a", "阿明"), f("b", "小美"), f("c", "大雄"))
        val last = mapOf("a" to 99L, "b" to 80L, "c" to null)
        assertEquals(listOf("c", "b", "a"), FriendSort.MISSED.apply(friends, 100L, lastInteraction = last).map { it.uid })
    }

    @Test fun pinnedStillFirst() {
        val friends = listOf(f("a", "阿明"), f("b", "小美"))
        val last = mapOf("a" to 99L, "b" to 80L)
        assertEquals(listOf("a", "b"), FriendSort.MISSED.apply(friends, 100L, setOf("a"), last).map { it.uid })
    }
}
