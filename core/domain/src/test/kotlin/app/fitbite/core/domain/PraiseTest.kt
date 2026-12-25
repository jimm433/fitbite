package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PraiseTest {
    @Test fun weekdayAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.PRAISE in FriendInteraction.suggestedFor(f, wed, 15))
        assertFalse(FriendInteraction.PRAISE in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = sat), sat, 15))
        assertFalse(FriendInteraction.PRAISE in FriendInteraction.suggestedFor(f, wed, 9))
        assertEquals("你也超棒的 🌟", FriendInteraction.mirrorLabel(FriendInteraction.PRAISE))
        assertEquals("誇你今天也很棒 🌟 回一聲吧", FriendFeed.inviteLine(FriendInteraction.PRAISE))
    }
}
