package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class EveningWalkAllTest {
    @Test fun weekdayEvening() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        assertEquals(FriendInteraction.EVENING_WALK, FriendInteraction.extraGreetAllOf(20, wed))
        assertNotEquals(FriendInteraction.EVENING_WALK, FriendInteraction.extraGreetAllOf(20, sat))
        assertEquals("揪大家飯後一起散散步 🌙（2 位）", FriendInteraction.extraGreetAllText(FriendInteraction.EVENING_WALK, 2))
    }
}
