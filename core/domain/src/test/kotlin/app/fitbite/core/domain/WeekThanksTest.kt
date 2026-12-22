package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekThanksTest {
    private val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null)
    private val sunday = LocalDate.of(2026, 12, 27).toEpochDay()
    private val saturday = LocalDate.of(2026, 12, 26).toEpochDay()

    @Test
    fun sundayDetection() {
        assertTrue(FriendInteraction.isSunday(sunday))
        assertFalse(FriendInteraction.isSunday(saturday))
    }

    @Test
    fun suggestedOnSundayAfternoonOnly() {
        assertTrue(FriendInteraction.WEEK_THANKS in FriendInteraction.suggestedFor(f, sunday, 15))
        assertFalse(FriendInteraction.WEEK_THANKS in FriendInteraction.suggestedFor(f, sunday, 10))
        assertFalse(FriendInteraction.WEEK_THANKS in FriendInteraction.suggestedFor(f, saturday, 15))
        assertFalse(FriendInteraction.WEEK_THANKS in FriendInteraction.suggestedFor(f.copy(paused = true), sunday, 15))
    }
}
