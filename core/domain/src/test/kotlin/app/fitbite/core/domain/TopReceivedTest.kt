package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TopReceivedTest {
    @Test fun topTypes() {
        val t = listOf(
            FriendInteraction.GOODNIGHT, FriendInteraction.GOODNIGHT, FriendInteraction.GOODNIGHT,
            FriendInteraction.HUG, FriendInteraction.HUG,
            FriendInteraction.THANKS, FriendInteraction.THANKS, FriendInteraction.WATER,
        )
        assertEquals("📨 對方最近最常送你：晚安 ×3、抱抱 ×2", FriendMemories.topReceived(t))
        assertNull(FriendMemories.topReceived(listOf(FriendInteraction.HUG)))
    }
}
