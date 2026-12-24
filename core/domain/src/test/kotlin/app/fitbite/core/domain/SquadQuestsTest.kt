package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SquadQuestsTest {
    @Test fun detailLine() {
        val a = FriendStatus("a", "A", "KAKA", 1, 1, 100L, null, questsDay = 100L)
        val b = FriendStatus("b", "B", "KAKA", 1, 1, 100L, null)
        assertEquals("喝水達標 0 位 · 小任務完成 1 位", FriendSquad.of(listOf(a, b), 100).detailLine())
        assertEquals("喝水達標 0 位", FriendSquad.of(listOf(b), 100).detailLine())
    }
}

class SquadAllQuestsTest {
    @Test fun allDone() {
        val a = FriendStatus("a", "A", "KAKA", 1, 1, 100L, null, questsDay = 100L)
        val b = FriendStatus("b", "B", "KAKA", 1, 1, 100L, null, questsDay = 100L)
        assertEquals("喝水達標 0 位 · 大家小任務都完成了 🎉", FriendSquad.of(listOf(a, b), 100).detailLine())
        assertEquals("喝水達標 0 位 · 小任務完成 1 位", FriendSquad.of(listOf(a), 100).detailLine())
    }
}
