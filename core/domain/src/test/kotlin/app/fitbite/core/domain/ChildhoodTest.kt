package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChildhoodTest {
    @Test fun weekdayEvening() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.CHILDHOOD in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 20))
        assertFalse(FriendInteraction.CHILDHOOD in FriendInteraction.suggestedFor(f, sat, 20))
        assertFalse(FriendInteraction.CHILDHOOD in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 17))
        assertEquals("我也聊一個 🪁", FriendInteraction.mirrorLabel(FriendInteraction.CHILDHOOD))
        assertEquals("想聽你聊聊小時候 🪁 回一聲吧", FriendFeed.inviteLine(FriendInteraction.CHILDHOOD))
    }
}
