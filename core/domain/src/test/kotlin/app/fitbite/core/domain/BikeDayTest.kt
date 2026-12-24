package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BikeDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun juneThird() {
        assertEquals(FriendInteraction.BIKE_DAY, FriendInteraction.holidayOn(d(2027, 6, 3)))
        assertNotEquals(FriendInteraction.BIKE_DAY, FriendInteraction.holidayOn(d(2027, 6, 4)))
        assertEquals("好呀，一起去騎車 🚲", FriendInteraction.mirrorLabel(FriendInteraction.BIKE_DAY))
    }
}
