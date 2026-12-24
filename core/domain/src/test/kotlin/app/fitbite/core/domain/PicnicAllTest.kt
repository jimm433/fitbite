package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PicnicAllTest {
    @Test fun mildWeekendMorning() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val julySat = LocalDate.of(2027, 7, 3).toEpochDay()
        assertEquals(FriendInteraction.PICNIC, FriendInteraction.extraGreetAllOf(11, sat))
        assertNotEquals(FriendInteraction.PICNIC, FriendInteraction.extraGreetAllOf(11, julySat))
        assertEquals("揪大家週末一起去野餐 🧺（3 位）", FriendInteraction.extraGreetAllText(FriendInteraction.PICNIC, 3))
    }
}
