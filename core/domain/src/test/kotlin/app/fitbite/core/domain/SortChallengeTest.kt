package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SortChallengeTest {
    private fun f(uid: String, name: String) = FriendStatus(uid, name, "KAKA", 1, 1, null, null)
    private fun c(vararg members: Pair<String, Set<Long>>) = Challenge(
        "c", Challenge.Type.LOG, startDay = 100, days = 7, ownerUid = "me",
        members = members.map { Challenge.Member(it.first, it.first, it.second) },
    )

    @Test fun order() {
        val friends = listOf(f("a", "A"), f("b", "B"), f("c", "C"))
        val ch = listOf(c("b" to setOf(102L), "c" to emptySet()))
        assertEquals(listOf("c", "b", "a"), FriendSort.CHALLENGE.apply(friends, 102, challenges = ch).map { it.uid })
    }
}
