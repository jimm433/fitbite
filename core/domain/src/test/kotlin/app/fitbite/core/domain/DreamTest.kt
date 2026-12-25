package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamTest {
    @Test fun weekendNight() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.DREAM in FriendInteraction.suggestedFor(f, sat, 21))
        assertFalse(FriendInteraction.DREAM in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 21))
        assertFalse(FriendInteraction.DREAM in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("我也說一個 🌠", FriendInteraction.mirrorLabel(FriendInteraction.DREAM))
        assertEquals("想聽聽你最近的小夢想 🌠 回一聲吧", FriendFeed.inviteLine(FriendInteraction.DREAM))
    }
}
