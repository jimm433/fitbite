package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoodnightInteractionTest {
    @Test
    fun suggestedOnlyAtNight() {
        val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null)
        assertTrue(FriendInteraction.GOODNIGHT in FriendInteraction.suggestedFor(f, 1L, 22))
        assertFalse(FriendInteraction.GOODNIGHT in FriendInteraction.suggestedFor(f, 1L, 15))
        assertFalse(FriendInteraction.GOODNIGHT in FriendInteraction.suggestedFor(f, 1L))
        assertFalse(FriendInteraction.GOODNIGHT in FriendInteraction.suggestedFor(f.copy(paused = true), 1L, 22))
    }
}
