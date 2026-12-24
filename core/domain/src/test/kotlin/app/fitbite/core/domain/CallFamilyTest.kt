package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallFamilyTest {
    @Test fun weekendAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.CALL_FAMILY in FriendInteraction.suggestedFor(f, sat, 14))
        assertFalse(FriendInteraction.CALL_FAMILY in FriendInteraction.suggestedFor(f, wed, 14))
        assertFalse(FriendInteraction.CALL_FAMILY in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("好，我也打給家人 📞", FriendInteraction.mirrorLabel(FriendInteraction.CALL_FAMILY))
        assertEquals("提醒你打通電話給家人 📞 回一聲吧", FriendFeed.inviteLine(FriendInteraction.CALL_FAMILY))
    }
}
