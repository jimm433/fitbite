package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class EnvironmentDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun juneFifth() {
        assertEquals(FriendInteraction.ENVIRONMENT_DAY, FriendInteraction.holidayOn(d(2027, 6, 5)))
        assertNotEquals(FriendInteraction.ENVIRONMENT_DAY, FriendInteraction.holidayOn(d(2027, 6, 6)))
        assertEquals("好，今天一起帶環保杯 🌱", FriendInteraction.mirrorLabel(FriendInteraction.ENVIRONMENT_DAY))
    }
}
