package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CookTest {
    @Test fun weekendAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.COOK in FriendInteraction.suggestedFor(f, sat, 15))
        assertFalse(FriendInteraction.COOK in FriendInteraction.suggestedFor(f, wed, 15))
        assertFalse(FriendInteraction.COOK in FriendInteraction.suggestedFor(f, sat, 10))
        assertEquals("好，我也來煮一道 🍳", FriendInteraction.mirrorLabel(FriendInteraction.COOK))
        assertEquals("揪你週末一起下廚 🍳 回一聲吧", FriendFeed.inviteLine(FriendInteraction.COOK))
    }
}
