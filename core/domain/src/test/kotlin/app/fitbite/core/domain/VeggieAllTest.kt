package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class VeggieAllTest {
    @Test fun weekendEvening() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        assertEquals(FriendInteraction.VEGGIE, FriendInteraction.extraGreetAllOf(19, sat))
        assertNotEquals(FriendInteraction.VEGGIE, FriendInteraction.extraGreetAllOf(19, wed))
        assertEquals("揪大家晚餐多吃一份青菜 🥦（3 位）", FriendInteraction.extraGreetAllText(FriendInteraction.VEGGIE, 3))
    }
}
