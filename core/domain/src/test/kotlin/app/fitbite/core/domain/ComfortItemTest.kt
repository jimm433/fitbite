package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComfortItemTest {
    @Test fun weekdayAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertFalse(FriendInteraction.COMFORT_ITEM in FriendInteraction.suggestedFor(f, sat, 16))
        assertTrue(FriendInteraction.COMFORT_ITEM in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 16))
        assertFalse(FriendInteraction.COMFORT_ITEM in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 9))
        assertEquals("我也分享一個 🧸", FriendInteraction.mirrorLabel(FriendInteraction.COMFORT_ITEM))
        assertEquals("想看看讓你覺得療癒的小東西 🧸 回一聲吧", FriendFeed.inviteLine(FriendInteraction.COMFORT_ITEM))
    }
}
