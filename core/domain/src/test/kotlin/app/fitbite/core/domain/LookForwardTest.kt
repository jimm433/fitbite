package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LookForwardTest {
    @Test fun weekdayMorning() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.LOOK_FORWARD in FriendInteraction.suggestedFor(f, wed, 7))
        assertFalse(FriendInteraction.LOOK_FORWARD in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = sat), sat, 7))
        assertFalse(FriendInteraction.LOOK_FORWARD in FriendInteraction.suggestedFor(f, wed, 12))
        assertEquals("我也分享一件 🌈", FriendInteraction.mirrorLabel(FriendInteraction.LOOK_FORWARD))
        assertEquals("跟你分享今天期待的事 🌈 回一聲吧", FriendFeed.inviteLine(FriendInteraction.LOOK_FORWARD))
    }
}
