package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeTipTest {
    @Test fun weekdayNoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.LIFE_TIP in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 12))
        assertFalse(FriendInteraction.LIFE_TIP in FriendInteraction.suggestedFor(f, sat, 12))
        assertFalse(FriendInteraction.LIFE_TIP in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 9))
        assertEquals("我也分享一個 🪄", FriendInteraction.mirrorLabel(FriendInteraction.LIFE_TIP))
        assertEquals("想跟你交換一個生活小撇步 🪄 回一聲吧", FriendFeed.inviteLine(FriendInteraction.LIFE_TIP))
    }
}
