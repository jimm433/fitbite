package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TryNewTest {
    @Test fun wednesday() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val thu = LocalDate.of(2027, 3, 11).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.isWednesday(wed))
        assertTrue(FriendInteraction.TRY_NEW in FriendInteraction.suggestedFor(f, wed, 17))
        assertFalse(FriendInteraction.TRY_NEW in FriendInteraction.suggestedFor(f, thu, 17))
        assertFalse(FriendInteraction.TRY_NEW in FriendInteraction.suggestedFor(f, wed, 12))
        assertEquals("好，我也試一道新菜 🥗", FriendInteraction.mirrorLabel(FriendInteraction.TRY_NEW))
        assertEquals("揪你今天試一道新菜色 🥗 回一聲吧", FriendFeed.inviteLine(FriendInteraction.TRY_NEW))
    }
}
