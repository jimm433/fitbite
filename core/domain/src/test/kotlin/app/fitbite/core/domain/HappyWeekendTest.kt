package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HappyWeekendTest {
    // epoch day 1 是 1970-01-02（週五），4 是週一。
    private val friday = 1L + 7 * 3000
    private val monday = 4L + 7 * 3000

    @Test fun fridayEvening_only() {
        assertTrue(FriendInteraction.isFriday(friday))
        val f = FriendStatus("a", "A", "KAKA", 1, 1, friday, null)
        assertTrue(FriendInteraction.HAPPY_WEEKEND in FriendInteraction.suggestedFor(f, friday, 18))
        assertFalse(FriendInteraction.HAPPY_WEEKEND in FriendInteraction.suggestedFor(f, friday, 12))
        assertFalse(FriendInteraction.HAPPY_WEEKEND in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = monday), monday, 18))
    }

    @Test fun replies() {
        assertEquals("也祝你週末愉快 🎉", FriendInteraction.mirrorLabel(FriendInteraction.HAPPY_WEEKEND))
        assertEquals("謝謝，你也週末愉快 🎉", ChatQuickLines.thanksLine(listOf(FriendInteraction.HAPPY_WEEKEND)))
    }
}
