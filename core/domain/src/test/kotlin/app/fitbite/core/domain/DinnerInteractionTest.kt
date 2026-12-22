package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DinnerInteractionTest {
    private val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null)

    @Test
    fun suggestedOnlyAroundDinner() {
        assertTrue(FriendInteraction.DINNER in FriendInteraction.suggestedFor(f, 1L, 18))
        assertFalse(FriendInteraction.DINNER in FriendInteraction.suggestedFor(f, 1L, 12))
        assertFalse(FriendInteraction.DINNER in FriendInteraction.suggestedFor(f, 1L, 21))
        assertFalse(FriendInteraction.DINNER in FriendInteraction.suggestedFor(f, 1L))
    }

    @Test
    fun notSuggestedWhilePaused() {
        assertFalse(FriendInteraction.DINNER in FriendInteraction.suggestedFor(f.copy(paused = true), 1L, 18))
    }
}
