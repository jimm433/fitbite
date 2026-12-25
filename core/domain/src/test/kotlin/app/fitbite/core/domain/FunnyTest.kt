package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FunnyTest {
    @Test fun weekdayNight() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.FUNNY in FriendInteraction.suggestedFor(f, wed, 20))
        assertFalse(FriendInteraction.FUNNY in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = sat), sat, 20))
        assertFalse(FriendInteraction.FUNNY in FriendInteraction.suggestedFor(f, wed, 9))
        assertEquals("哈哈，我也有一件好笑的事 😄", FriendInteraction.mirrorLabel(FriendInteraction.FUNNY))
        assertEquals("想跟你分享一件好笑的事 😄 回一聲吧", FriendFeed.inviteLine(FriendInteraction.FUNNY))
    }
}
