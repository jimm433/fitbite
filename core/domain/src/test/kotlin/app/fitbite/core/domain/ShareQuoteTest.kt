package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareQuoteTest {
    @Test fun weekendAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.SHARE_QUOTE in FriendInteraction.suggestedFor(f, sat, 16))
        assertFalse(FriendInteraction.SHARE_QUOTE in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 16))
        assertFalse(FriendInteraction.SHARE_QUOTE in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("我也分享一句 🔖", FriendInteraction.mirrorLabel(FriendInteraction.SHARE_QUOTE))
        assertEquals("想聽你最近喜歡的一句話 🔖 回一聲吧", FriendFeed.inviteLine(FriendInteraction.SHARE_QUOTE))
    }
}
