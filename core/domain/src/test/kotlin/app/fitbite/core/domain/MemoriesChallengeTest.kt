package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MemoriesChallengeTest {
    private fun c(id: String, start: Long, vararg uids: String) =
        Challenge(id, Challenge.Type.LOG, start, 7, "me", uids.map { Challenge.Member(it, it, emptySet()) })

    @Test fun countsSharedChallenges() {
        val list = listOf(c("1", 80L, "me", "a"), c("2", 98L, "me", "a"), c("3", 98L, "me", "b"))
        assertEquals("🏁 一起參加過 2 個挑戰（進行中 1 個）", FriendMemories.challengeLine(list, "a", 100L))
        assertEquals("🏁 一起參加過 1 個挑戰", FriendMemories.challengeLine(listOf(c("1", 80L, "me", "a")), "a", 100L))
        assertNull(FriendMemories.challengeLine(list, "z", 100L))
    }
}
