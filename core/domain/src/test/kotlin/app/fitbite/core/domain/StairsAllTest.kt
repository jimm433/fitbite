package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class StairsAllTest {
    @Test fun weekdayMorning() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        assertEquals(FriendInteraction.STAIRS, FriendInteraction.extraGreetAllOf(11, wed))
        assertNotEquals(FriendInteraction.STAIRS, FriendInteraction.extraGreetAllOf(11, sat))
        assertEquals("揪大家一起走一段樓梯 🪜（2 位）", FriendInteraction.extraGreetAllText(FriendInteraction.STAIRS, 2))
    }
}
