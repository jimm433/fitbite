package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TeaBreakAllTest {
    @Test fun weekdayAfternoon() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val julyWed = LocalDate.of(2027, 7, 7).toEpochDay()
        assertEquals(FriendInteraction.TEA_BREAK, FriendInteraction.extraGreetAllOf(15, wed))
        assertNotEquals(FriendInteraction.TEA_BREAK, FriendInteraction.extraGreetAllOf(15, sat))
        assertEquals(FriendInteraction.COOL_DOWN, FriendInteraction.extraGreetAllOf(15, julyWed))
        assertEquals("揪大家下午喝杯茶休息一下 🍵（3 位）", FriendInteraction.extraGreetAllText(FriendInteraction.TEA_BREAK, 3))
    }
}
