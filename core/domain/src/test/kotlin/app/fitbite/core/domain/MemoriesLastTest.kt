package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MemoriesLastTest {
    @Test fun lastInteractionLine() {
        assertEquals("💬 今天有互動過", FriendMemories.lastLine(100L, 100L))
        assertEquals("💬 上次互動是昨天", FriendMemories.lastLine(99L, 100L))
        assertEquals("💬 上次互動是 12 天前", FriendMemories.lastLine(88L, 100L))
        assertNull(FriendMemories.lastLine(null, 100L))
    }
}
