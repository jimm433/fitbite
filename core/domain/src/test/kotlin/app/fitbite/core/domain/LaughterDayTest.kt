package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class LaughterDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun firstSundayOfMay() {
        assertEquals(FriendInteraction.LAUGHTER_DAY, FriendInteraction.holidayOn(d(2027, 5, 2)))
        assertEquals(FriendInteraction.LAUGHTER_DAY, FriendInteraction.holidayOn(d(2028, 5, 7)))
        assertNotEquals(FriendInteraction.LAUGHTER_DAY, FriendInteraction.holidayOn(d(2027, 5, 9)))
        assertNotEquals(FriendInteraction.LAUGHTER_DAY, FriendInteraction.holidayOn(d(2027, 5, 1)))
        assertEquals("哈哈，你也要笑一個 😆", FriendInteraction.mirrorLabel(FriendInteraction.LAUGHTER_DAY))
    }
}
