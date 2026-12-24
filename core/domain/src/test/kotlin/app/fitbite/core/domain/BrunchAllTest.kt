package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BrunchAllTest {
    @Test fun weekendMorning() {
        val sat = LocalDate.of(2027, 4, 10).toEpochDay()
        val wed = LocalDate.of(2027, 4, 14).toEpochDay()
        assertEquals(FriendInteraction.BRUNCH, FriendInteraction.extraGreetAllOf(10, sat))
        assertNotEquals(FriendInteraction.BRUNCH, FriendInteraction.extraGreetAllOf(10, wed))
        assertEquals("揪大家週末好好吃頓早午餐 🥞（2 位）", FriendInteraction.extraGreetAllText(FriendInteraction.BRUNCH, 2))
    }
}
