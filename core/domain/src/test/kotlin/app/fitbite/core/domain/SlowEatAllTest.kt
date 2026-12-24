package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SlowEatAllTest {
    @Test fun weekendNoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        assertEquals(FriendInteraction.SLOW_EAT, FriendInteraction.extraGreetAllOf(12, sat))
        assertNotEquals(FriendInteraction.SLOW_EAT, FriendInteraction.extraGreetAllOf(12, wed))
        assertEquals("提醒大家午餐慢慢吃 🐢（3 位）", FriendInteraction.extraGreetAllText(FriendInteraction.SLOW_EAT, 3))
    }
}
