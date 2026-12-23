package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SunshineAllTest {
    @Test fun weekdayNoon() {
        assertEquals(FriendInteraction.SUNSHINE, FriendInteraction.greetAllOf(12, 4L + 7 * 3000))
        assertNull(FriendInteraction.greetAllOf(12, 2L + 7 * 3000))
        assertNull(FriendInteraction.greetAllOf(12))
    }
}
