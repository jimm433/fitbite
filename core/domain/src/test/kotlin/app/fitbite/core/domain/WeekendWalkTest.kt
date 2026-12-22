package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeekendWalkTest {
    private val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null)
    private val saturday = LocalDate.of(2026, 12, 26).toEpochDay()
    private val monday = LocalDate.of(2026, 12, 21).toEpochDay()

    @Test
    fun weekendDetection() {
        assertTrue(FriendInteraction.isWeekend(saturday))
        assertTrue(FriendInteraction.isWeekend(saturday + 1))
        assertFalse(FriendInteraction.isWeekend(monday))
        assertFalse(FriendInteraction.isWeekend(saturday - 1))
    }

    @Test
    fun suggestedOnWeekendDaytimeOnly() {
        assertTrue(FriendInteraction.WEEKEND_WALK in FriendInteraction.suggestedFor(f, saturday, 10))
        assertFalse(FriendInteraction.WEEKEND_WALK in FriendInteraction.suggestedFor(f, saturday, 20))
        assertFalse(FriendInteraction.WEEKEND_WALK in FriendInteraction.suggestedFor(f, monday, 10))
        assertFalse(FriendInteraction.WEEKEND_WALK in FriendInteraction.suggestedFor(f.copy(paused = true), saturday, 10))
    }
}
