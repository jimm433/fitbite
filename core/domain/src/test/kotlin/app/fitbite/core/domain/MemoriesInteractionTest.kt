package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoriesInteractionTest {
    @Test fun countsLastThirtyDays() {
        assertEquals("💌 這 30 天有 2 天互相關心", FriendMemories.interactionLine(setOf(60L, 71L, 100L), 100L))
        assertNull(FriendMemories.interactionLine(setOf(10L), 100L))
    }

    @Test fun appearsInMemories() {
        val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null)
        assertTrue(FriendMemories.lines(f, 100L, emptySet(), setOf(99L)).contains("💌 這 30 天有 1 天互相關心"))
    }
}
