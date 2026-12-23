package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoodLuckTest {
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, null, null)
    private val monday = 4L + 7 * 3000
    private val saturday = 2L + 7 * 3000

    @Test fun weekdayMorning() {
        assertTrue(FriendInteraction.GOOD_LUCK in FriendInteraction.suggestedFor(f, monday, 8))
        assertFalse(FriendInteraction.GOOD_LUCK in FriendInteraction.suggestedFor(f, monday, 11))
        assertFalse(FriendInteraction.GOOD_LUCK in FriendInteraction.suggestedFor(f, saturday, 8))
        assertEquals("也祝你順利 🍀", FriendInteraction.mirrorLabel(FriendInteraction.GOOD_LUCK))
    }
}
