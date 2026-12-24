package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WellDoneTest {
    private val wed = LocalDate.of(2026, 12, 23).toEpochDay()
    private val sat = LocalDate.of(2026, 12, 26).toEpochDay()
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)

    @Test fun weekdayEvening() {
        assertTrue(FriendInteraction.WELL_DONE in FriendInteraction.suggestedFor(f, wed, 17))
        assertFalse(FriendInteraction.WELL_DONE in FriendInteraction.suggestedFor(f, sat, 17))
        assertFalse(FriendInteraction.WELL_DONE in FriendInteraction.suggestedFor(f, wed, 20))
        assertEquals(FriendInteraction.WELL_DONE, FriendInteraction.extraGreetAllOf(18, wed))
        assertEquals(FriendInteraction.VEGGIE, FriendInteraction.extraGreetAllOf(18, sat))
        assertEquals("跟大家說聲辛苦了 🍵（2 位）", FriendInteraction.extraGreetAllText(FriendInteraction.WELL_DONE, 2))
        assertEquals("你也辛苦了 🍵", FriendInteraction.mirrorLabel(FriendInteraction.WELL_DONE))
        assertEquals("謝謝，你也辛苦了，好好休息 🍵", ChatQuickLines.thanksLine(listOf(FriendInteraction.WELL_DONE)))
    }
}
