package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShowRecTest {
    @Test fun weekendEvening() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.SHOW_REC in FriendInteraction.suggestedFor(f, sat, 19))
        assertFalse(FriendInteraction.SHOW_REC in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 19))
        assertFalse(FriendInteraction.SHOW_REC in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("我也推薦一部給你 🎬", FriendInteraction.mirrorLabel(FriendInteraction.SHOW_REC))
        assertEquals("推薦你一部好看的 🎬 回一聲吧", FriendFeed.inviteLine(FriendInteraction.SHOW_REC))
    }
}
