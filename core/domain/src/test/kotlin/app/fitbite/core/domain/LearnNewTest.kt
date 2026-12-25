package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnNewTest {
    @Test fun weekdayEvening() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.LEARN_NEW in FriendInteraction.suggestedFor(f, wed, 20))
        assertFalse(FriendInteraction.LEARN_NEW in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = sat), sat, 20))
        assertFalse(FriendInteraction.LEARN_NEW in FriendInteraction.suggestedFor(f, wed, 9))
        assertEquals("我也來學一點 💡", FriendInteraction.mirrorLabel(FriendInteraction.LEARN_NEW))
        assertEquals("邀你一起學點新東西 💡 回一聲吧", FriendFeed.inviteLine(FriendInteraction.LEARN_NEW))
    }
}
