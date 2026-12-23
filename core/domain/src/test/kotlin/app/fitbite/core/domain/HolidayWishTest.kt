package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayWishTest {
    private fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day).toEpochDay()

    @Test fun holidays() {
        assertEquals(FriendInteraction.XMAS, FriendInteraction.holidayOn(d(2026, 12, 24)))
        assertEquals(FriendInteraction.XMAS, FriendInteraction.holidayOn(d(2026, 12, 25)))
        assertEquals(FriendInteraction.NEW_YEAR, FriendInteraction.holidayOn(d(2026, 12, 31)))
        assertEquals(FriendInteraction.NEW_YEAR, FriendInteraction.holidayOn(d(2027, 1, 1)))
        assertNull(FriendInteraction.holidayOn(d(2026, 12, 23)))
    }

    @Test fun suggestedOnlyOnHoliday() {
        val xmas = d(2026, 12, 25)
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, xmas, null)
        assertTrue(FriendInteraction.XMAS in FriendInteraction.suggestedFor(f, xmas, 12))
        assertFalse(FriendInteraction.XMAS in FriendInteraction.suggestedFor(f, xmas - 2, 12))
    }
}
