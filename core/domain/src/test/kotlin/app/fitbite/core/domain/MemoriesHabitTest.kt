package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MemoriesHabitTest {
    @Test fun countsHabits() {
        val t = listOf(FriendInteraction.STRETCH, FriendInteraction.SUNSHINE, FriendInteraction.HUG)
        assertEquals("📨 對方最近揪你一起做好習慣 2 次 🌱", FriendMemories.habitsReceived(t))
        assertNull(FriendMemories.habitsReceived(listOf(FriendInteraction.FRUIT, FriendInteraction.HUG)))
    }
}
