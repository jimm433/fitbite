package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MemoryKindsTest {
    @Test fun kinds() {
        val four = listOf(FriendInteraction.CHEER, FriendInteraction.HUG, FriendInteraction.WATER, FriendInteraction.HUG, FriendInteraction.SLOW_EAT)
        assertEquals("📨 對方最近用 4 種方式關心你 💝", FriendMemories.kindsReceived(four))
        assertNull(FriendMemories.kindsReceived(listOf(FriendInteraction.CHEER, FriendInteraction.HUG, FriendInteraction.WATER, FriendInteraction.THANKS)))
    }
}
