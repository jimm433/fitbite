package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TopReceivedTest {
    @Test fun mostFrequentKind() {
        val types = listOf(
            FriendInteraction.HUG, FriendInteraction.HUG, FriendInteraction.HUG,
            FriendInteraction.CHEER, FriendInteraction.THANKS, FriendInteraction.THANKS, FriendInteraction.THANKS, FriendInteraction.THANKS,
        )
        assertEquals("📨 對方最常送你「${FriendInteraction.HUG.label}」（3 次）", FriendMemories.topReceived(types))
        assertNull(FriendMemories.topReceived(listOf(FriendInteraction.HUG, FriendInteraction.HUG)))
        assertNull(FriendMemories.topReceived(List(5) { FriendInteraction.THANKS }))
    }
}
