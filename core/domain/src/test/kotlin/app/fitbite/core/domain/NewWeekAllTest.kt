package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class NewWeekAllTest {
    private val marMonday = LocalDate.of(2027, 3, 1).toEpochDay()
    private val decMonday = LocalDate.of(2026, 12, 28).toEpochDay()

    @Test fun mondayLateMorning() {
        assertEquals(FriendInteraction.GOOD_LUCK, FriendInteraction.extraGreetAllOf(8, marMonday))
        assertEquals(FriendInteraction.NEW_WEEK, FriendInteraction.extraGreetAllOf(10, marMonday))
        assertEquals(FriendInteraction.NEW_WEEK, FriendInteraction.extraGreetAllOf(11, decMonday))
        assertEquals("跟大家說新的一週一起慢慢來 🌱（3 位）", FriendInteraction.extraGreetAllText(FriendInteraction.NEW_WEEK, 3))
    }
}
