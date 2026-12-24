package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaBreakTest {
    @Test fun weekdayAfternoon() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.TEA_BREAK in FriendInteraction.suggestedFor(f, wed, 15))
        assertFalse(FriendInteraction.TEA_BREAK in FriendInteraction.suggestedFor(f, wed, 18))
        assertFalse(FriendInteraction.TEA_BREAK in FriendInteraction.suggestedFor(f, sat, 15))
        assertEquals("一起喝杯茶休息一下 🍵", FriendInteraction.mirrorLabel(FriendInteraction.TEA_BREAK))
        assertEquals("揪你下午喝杯茶休息一下 🍵 回一聲吧", FriendFeed.inviteLine(FriendInteraction.TEA_BREAK))
    }
}
