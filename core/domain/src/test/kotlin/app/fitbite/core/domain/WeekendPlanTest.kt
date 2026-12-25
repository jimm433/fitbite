package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekendPlanTest {
    @Test fun fridayNoon() {
        val fri = LocalDate.of(2027, 3, 12).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, fri, null)
        assertTrue(FriendInteraction.WEEKEND_PLAN in FriendInteraction.suggestedFor(f, fri, 12))
        assertFalse(FriendInteraction.WEEKEND_PLAN in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 12))
        assertFalse(FriendInteraction.WEEKEND_PLAN in FriendInteraction.suggestedFor(f, fri, 9))
        assertEquals("我也說說我的計畫 🗓️", FriendInteraction.mirrorLabel(FriendInteraction.WEEKEND_PLAN))
        assertEquals("想聽聽你的週末計畫 🗓️ 回一聲吧", FriendFeed.inviteLine(FriendInteraction.WEEKEND_PLAN))
    }
}
