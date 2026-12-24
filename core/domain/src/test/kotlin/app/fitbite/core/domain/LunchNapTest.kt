package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LunchNapTest {
    @Test fun weekdayNoon() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.LUNCH_NAP in FriendInteraction.suggestedFor(f, wed, 12))
        assertFalse(FriendInteraction.LUNCH_NAP in FriendInteraction.suggestedFor(f, sat, 12))
        assertFalse(FriendInteraction.LUNCH_NAP in FriendInteraction.suggestedFor(f, wed, 16))
        assertEquals("我也閉眼休息一下 😴", FriendInteraction.mirrorLabel(FriendInteraction.LUNCH_NAP))
        assertEquals("揪你午休一下 😴 回一聲吧", FriendFeed.inviteLine(FriendInteraction.LUNCH_NAP))
    }
}
