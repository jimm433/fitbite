package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CookAllTest {
    @Test fun saturdayAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val sun = LocalDate.of(2027, 3, 7).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        assertEquals(FriendInteraction.COOK, FriendInteraction.extraGreetAllOf(15, sat))
        assertEquals(FriendInteraction.MEAL_PREP, FriendInteraction.extraGreetAllOf(15, sun))
        assertEquals(FriendInteraction.COOK, FriendInteraction.extraGreetAllOf(14, sun))
        assertNotEquals(FriendInteraction.COOK, FriendInteraction.extraGreetAllOf(15, wed))
        assertEquals("揪大家週末一起下廚 🍳（2 位）", FriendInteraction.extraGreetAllText(FriendInteraction.COOK, 2))
    }
}
