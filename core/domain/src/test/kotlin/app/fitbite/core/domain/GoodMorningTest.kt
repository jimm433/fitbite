package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoodMorningTest {
    private val today = 20000L
    private val f = FriendStatus("u", "小美", "KAKA", 1, 1, today, null)

    @Test fun morningOnly() {
        assertTrue(FriendInteraction.GOOD_MORNING in FriendInteraction.suggestedFor(f, today, 7))
        assertFalse(FriendInteraction.GOOD_MORNING in FriendInteraction.suggestedFor(f, today, 5))
        assertFalse(FriendInteraction.GOOD_MORNING in FriendInteraction.suggestedFor(f, today, 10))
    }

    @Test fun mirror() {
        assertEquals("也說早安 ☀️", FriendInteraction.mirrorLabel(FriendInteraction.GOOD_MORNING))
    }
}
