package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnniversaryInteractionTest {
    @Test fun onlyOnAnniversary() {
        val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, friendSinceDay = 1L)
        assertTrue(FriendInteraction.ANNIVERSARY in FriendInteraction.suggestedFor(f, 30L))
        assertFalse(FriendInteraction.ANNIVERSARY in FriendInteraction.suggestedFor(f, 31L))
        // 暫停分享時也可以送。
        assertTrue(FriendInteraction.ANNIVERSARY in FriendInteraction.suggestedFor(f.copy(paused = true), 7L))
    }
}
