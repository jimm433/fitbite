package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class BedtimeStretchAllTest {
    @Test fun ninePm() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        assertEquals(FriendInteraction.BEDTIME_STRETCH, FriendInteraction.extraGreetAllOf(21, wed))
        assertEquals(FriendInteraction.PHONE_DOWN, FriendInteraction.extraGreetAllOf(22, wed))
        assertEquals("揪大家睡前一起拉拉筋 🧘（3 位）", FriendInteraction.extraGreetAllText(FriendInteraction.BEDTIME_STRETCH, 3))
    }
}
