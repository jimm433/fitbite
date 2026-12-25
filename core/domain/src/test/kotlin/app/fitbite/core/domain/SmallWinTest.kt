package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmallWinTest {
    @Test fun weekendEvening() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.SMALL_WIN in FriendInteraction.suggestedFor(f, sat, 19))
        assertFalse(FriendInteraction.SMALL_WIN in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 19))
        assertFalse(FriendInteraction.SMALL_WIN in FriendInteraction.suggestedFor(f, sat, 17))
        assertEquals("我也分享一個 👣", FriendInteraction.mirrorLabel(FriendInteraction.SMALL_WIN))
        assertEquals("想聽你分享這週的小進步 👣 回一聲吧", FriendFeed.inviteLine(FriendInteraction.SMALL_WIN))
    }
}
