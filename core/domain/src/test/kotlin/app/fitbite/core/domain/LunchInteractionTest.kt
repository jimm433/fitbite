package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LunchInteractionTest {
    @Test
    fun suggestedOnlyAroundLunch() {
        val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null)
        assertTrue(FriendInteraction.LUNCH in FriendInteraction.suggestedFor(f, 1L, 11))
        assertFalse(FriendInteraction.LUNCH in FriendInteraction.suggestedFor(f, 1L, 15))
        assertFalse(FriendInteraction.LUNCH in FriendInteraction.suggestedFor(f, 1L))
        assertFalse(FriendInteraction.LUNCH in FriendInteraction.suggestedFor(f.copy(paused = true), 1L, 11))
    }
}
