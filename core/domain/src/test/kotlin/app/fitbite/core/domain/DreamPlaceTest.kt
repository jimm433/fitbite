package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamPlaceTest {
    @Test fun weekendAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.DREAM_PLACE in FriendInteraction.suggestedFor(f, sat, 15))
        assertFalse(FriendInteraction.DREAM_PLACE in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 15))
        assertFalse(FriendInteraction.DREAM_PLACE in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("我也想去一個地方 🗺️", FriendInteraction.mirrorLabel(FriendInteraction.DREAM_PLACE))
        assertEquals("想聽你最近想去哪裡走走 🗺️ 回一聲吧", FriendFeed.inviteLine(FriendInteraction.DREAM_PLACE))
    }
}
