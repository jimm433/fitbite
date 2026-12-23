package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MemoriesChallengeDaysTest {
    private fun c(id: String, me: Set<Long>, f: Set<Long>) = Challenge(
        id, Challenge.Type.LOG, startDay = 100, days = 7, ownerUid = "me",
        members = listOf(Challenge.Member("me", "我", me), Challenge.Member("f", "小美", f)),
    )

    @Test fun days() {
        val list = listOf(c("a", setOf(100, 101, 102), setOf(101, 102)), c("b", setOf(102, 103), setOf(102, 103)))
        assertEquals("✅ 在挑戰裡一起打勾 3 天", FriendMemories.challengeDaysLine(list, "me", "f", 110))
        assertNull(FriendMemories.challengeDaysLine(list, null, "f", 110))
        assertNull(FriendMemories.challengeDaysLine(listOf(c("a", setOf(100), setOf(101))), "me", "f", 110))
    }
}
