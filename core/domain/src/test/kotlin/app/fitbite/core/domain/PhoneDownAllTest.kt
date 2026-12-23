package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneDownAllTest {
    @Test fun lateNightOnly() {
        assertEquals(FriendInteraction.PHONE_DOWN, FriendInteraction.extraGreetAllOf(22))
        assertEquals(FriendInteraction.PHONE_DOWN, FriendInteraction.extraGreetAllOf(23))
        assertNull(FriendInteraction.extraGreetAllOf(21))
        assertNull(FriendInteraction.extraGreetAllOf(9))
    }
}
