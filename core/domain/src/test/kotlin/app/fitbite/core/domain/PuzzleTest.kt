package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleTest {
    @Test fun weekendAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.PUZZLE in FriendInteraction.suggestedFor(f, sat, 13))
        assertFalse(FriendInteraction.PUZZLE in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 13))
        assertFalse(FriendInteraction.PUZZLE in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("我來猜猜看 🧩", FriendInteraction.mirrorLabel(FriendInteraction.PUZZLE))
        assertEquals("出個小謎題給你 🧩 回一聲吧", FriendFeed.inviteLine(FriendInteraction.PUZZLE))
    }
}
