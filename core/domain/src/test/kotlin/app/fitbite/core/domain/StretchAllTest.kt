package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StretchAllTest {
    private val weekday = 4L + 7 * 3000
    private val saturday = 2L + 7 * 3000

    @Test fun weekdayAfternoon() {
        assertEquals(FriendInteraction.STRETCH, FriendInteraction.greetAllOf(15, weekday))
        assertNull(FriendInteraction.greetAllOf(15, saturday))
        assertNull(FriendInteraction.greetAllOf(15))
    }
}
