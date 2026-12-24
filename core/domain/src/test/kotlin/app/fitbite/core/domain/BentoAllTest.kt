package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BentoAllTest {
    @Test fun sundayEightPm() {
        val sun = LocalDate.of(2027, 3, 7).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        assertEquals(FriendInteraction.BENTO, FriendInteraction.extraGreetAllOf(20, sun))
        assertEquals(FriendInteraction.BEDTIME_STRETCH, FriendInteraction.extraGreetAllOf(21, sun))
        assertNull(FriendInteraction.extraGreetAllOf(20, sat))
        assertEquals("約大家明天一起帶便當 🍱（2 位）", FriendInteraction.extraGreetAllText(FriendInteraction.BENTO, 2))
    }
}
