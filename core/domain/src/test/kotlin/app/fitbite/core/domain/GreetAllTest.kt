package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GreetAllTest {
    @Test fun byHour() {
        assertEquals(FriendInteraction.GOOD_MORNING, FriendInteraction.greetAllOf(7))
        assertEquals(FriendInteraction.GOODNIGHT, FriendInteraction.greetAllOf(22))
        assertNull(FriendInteraction.greetAllOf(14))
        assertNull(FriendInteraction.greetAllOf(2))
    }
}
