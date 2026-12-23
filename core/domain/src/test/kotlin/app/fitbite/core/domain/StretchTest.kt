package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StretchTest {
    // 1970-01-05 是週一（epoch day 4），1970-01-03 是週六（epoch day 2）。
    private val weekday = 4L + 7 * 3000
    private val saturday = 2L + 7 * 3000
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, weekday, null)

    @Test fun weekdayAfternoon_only() {
        assertTrue(FriendInteraction.STRETCH in FriendInteraction.suggestedFor(f, weekday, 15))
        assertFalse(FriendInteraction.STRETCH in FriendInteraction.suggestedFor(f, weekday, 10))
        assertFalse(FriendInteraction.STRETCH in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = saturday), saturday, 15))
    }

    @Test fun replies() {
        assertEquals("好，一起動一動 🙆", FriendInteraction.mirrorLabel(FriendInteraction.STRETCH))
        assertEquals("好，我也起來伸展一下 🙆", ChatQuickLines.thanksLine(listOf(FriendInteraction.STRETCH)))
    }
}
