package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryTest {
    @Test fun weekendAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.DISCOVERY in FriendInteraction.suggestedFor(f, sat, 14))
        assertFalse(FriendInteraction.DISCOVERY in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 14))
        assertFalse(FriendInteraction.DISCOVERY in FriendInteraction.suggestedFor(f, sat, 11))
        assertEquals("我也分享一個 🔍", FriendInteraction.mirrorLabel(FriendInteraction.DISCOVERY))
        assertEquals("想聽你分享最近的小發現 🔍 回一聲吧", FriendFeed.inviteLine(FriendInteraction.DISCOVERY))
    }
}
