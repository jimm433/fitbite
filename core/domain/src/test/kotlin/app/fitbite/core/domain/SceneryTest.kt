package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneryTest {
    @Test fun weekendAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.SCENERY in FriendInteraction.suggestedFor(f, sat, 15))
        assertFalse(FriendInteraction.SCENERY in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 15))
        assertFalse(FriendInteraction.SCENERY in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("我也分享一張給你 🏞️", FriendInteraction.mirrorLabel(FriendInteraction.SCENERY))
        assertEquals("跟你分享路上看到的風景 🏞️ 回一聲吧", FriendFeed.inviteLine(FriendInteraction.SCENERY))
    }
}
