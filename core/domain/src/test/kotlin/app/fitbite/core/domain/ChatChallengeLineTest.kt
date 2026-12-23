package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatChallengeLineTest {
    private fun c(me: Set<Long>, friend: Set<Long>) = Challenge(
        "c", Challenge.Type.LOG, startDay = 100, days = 7, ownerUid = "me",
        members = listOf(Challenge.Member("me", "我", me), Challenge.Member("f", "小美", friend)),
    )

    @Test fun lines() {
        assertEquals("今天挑戰大家都完成了 🙌", ChatQuickLines.challengeLine(listOf(c(setOf(102), setOf(102))), "f", 102))
        assertEquals("看到你挑戰打勾了，我也要跟上 💪", ChatQuickLines.challengeLine(listOf(c(emptySet(), setOf(102))), "f", 102))
        assertEquals("挑戰今天也一起加油 💪", ChatQuickLines.challengeLine(listOf(c(emptySet(), emptySet())), "f", 102))
        assertNull(ChatQuickLines.challengeLine(listOf(c(emptySet(), emptySet())), "x", 102))
        assertNull(ChatQuickLines.challengeLine(listOf(c(emptySet(), emptySet())), "f", 120))
        val end = c(emptySet(), emptySet()).endDay
        assertEquals("這次挑戰辛苦了，下次再一起 💪", ChatQuickLines.challengeLine(listOf(c(emptySet(), emptySet())), "f", end + 2))
        assertNull(ChatQuickLines.challengeLine(listOf(c(emptySet(), emptySet())), "f", end + 4))
    }

    @Test fun inQuickLines() {
        val f = FriendStatus("f", "小美", "KAKA", 1, 1, null, null)
        val lines = ChatQuickLines.forFriend(f, 102, 15, challenges = listOf(c(setOf(102), setOf(102))))
        assertEquals("今天挑戰大家都完成了 🙌", lines.first())
    }
}
