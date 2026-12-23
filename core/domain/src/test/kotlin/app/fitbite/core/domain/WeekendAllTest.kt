package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WeekendAllTest {
    private val friday = 1L + 7 * 3000

    @Test fun fridayEvening_thenGoodnight() {
        assertEquals(FriendInteraction.HAPPY_WEEKEND, FriendInteraction.greetAllOf(18, friday))
        assertEquals(FriendInteraction.GOODNIGHT, FriendInteraction.greetAllOf(22, friday))
    }
}
