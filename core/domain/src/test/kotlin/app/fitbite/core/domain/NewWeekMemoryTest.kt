package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NewWeekMemoryTest {
    @Test fun memory() {
        assertNull(FriendMemories.newWeeksReceived(listOf(FriendInteraction.NEW_WEEK)))
        assertEquals("📨 對方最近 2 個週一都跟你說新的一週一起慢慢來 🌱", FriendMemories.newWeeksReceived(List(2) { FriendInteraction.NEW_WEEK }))
    }
}
