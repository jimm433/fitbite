package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BedtimeStretchTest {
    @Test fun lateEvening() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.BEDTIME_STRETCH in FriendInteraction.suggestedFor(f, wed, 21))
        assertTrue(FriendInteraction.BEDTIME_STRETCH in FriendInteraction.suggestedFor(f, wed, 22))
        assertFalse(FriendInteraction.BEDTIME_STRETCH in FriendInteraction.suggestedFor(f, wed, 18))
        assertEquals("一起拉拉筋，晚安 🧘", FriendInteraction.mirrorLabel(FriendInteraction.BEDTIME_STRETCH))
        assertEquals("揪你睡前拉拉筋放鬆一下 🧘 回一聲吧", FriendFeed.inviteLine(FriendInteraction.BEDTIME_STRETCH))
    }
}
