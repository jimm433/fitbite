package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GratefulTest {
    @Test fun weekdayNight() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertFalse(FriendInteraction.GRATEFUL in FriendInteraction.suggestedFor(f, sat, 21))
        assertTrue(FriendInteraction.GRATEFUL in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 21))
        assertFalse(FriendInteraction.GRATEFUL in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 9))
        assertEquals("我也說一件 🌻", FriendInteraction.mirrorLabel(FriendInteraction.GRATEFUL))
        assertEquals("想跟你交換一件今天感謝的事 🌻 回一聲吧", FriendFeed.inviteLine(FriendInteraction.GRATEFUL))
    }
}
