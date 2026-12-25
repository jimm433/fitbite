package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HobbyTest {
    @Test fun weekendEvening() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.HOBBY in FriendInteraction.suggestedFor(f, sat, 19))
        assertFalse(FriendInteraction.HOBBY in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 19))
        assertFalse(FriendInteraction.HOBBY in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("好，我也做點喜歡的事 🎨", FriendInteraction.mirrorLabel(FriendInteraction.HOBBY))
        assertEquals("揪你週末晚上做點喜歡的事 🎨 回一聲吧", FriendFeed.inviteLine(FriendInteraction.HOBBY))
    }
}
