package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendMemoriesTest {
    private val today = 20_000L

    @Test
    fun longestRunFindsBestStretch() {
        assertEquals(0, FriendMemories.longestRun(emptySet()))
        assertEquals(3, FriendMemories.longestRun(setOf(1L, 2L, 5L, 6L, 7L, 9L)))
    }

    @Test
    fun buildsLines() {
        val f = FriendStatus("a", "阿明", "KAKA", 1, 12, today, null, friendSinceDay = today - 9)
        val lines = FriendMemories.lines(f, today, setOf(today - 4, today - 1, today))
        assertEquals("🤝 成為好友第 10 天", lines[0])
        assertTrue("📅 一起記錄過 3 天，最長連續 2 天" in lines)
        assertTrue("🔥 現在一起連續 2 天" in lines)
        assertTrue("⭐ 阿明 目前連續記錄 12 天" in lines)
        val none = FriendMemories.lines(f.copy(paused = true), today, emptySet())
        assertTrue(none.any { it.startsWith("📅 還沒有") })
        assertTrue(none.none { it.startsWith("⭐") })
    }
}
