package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GroceryTest {
    @Test fun weekendLateAfternoon() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.GROCERY in FriendInteraction.suggestedFor(f, sat, 16))
        assertTrue(FriendInteraction.GROCERY in FriendInteraction.suggestedFor(f, sat, 17))
        assertFalse(FriendInteraction.GROCERY in FriendInteraction.suggestedFor(f, sat, 12))
        assertFalse(FriendInteraction.GROCERY in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 16))
        assertEquals("好呀，一起去買菜 🛒", FriendInteraction.mirrorLabel(FriendInteraction.GROCERY))
        assertEquals("揪你週末一起去買菜 🛒 回一聲吧", FriendFeed.inviteLine(FriendInteraction.GROCERY))
    }
}
