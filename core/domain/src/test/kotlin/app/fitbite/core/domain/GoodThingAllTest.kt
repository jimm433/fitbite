package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoodThingAllTest {
    private val monday = 4L + 7 * 3000

    @Test fun greetAllEvening() {
        assertEquals(FriendInteraction.GOOD_THING, FriendInteraction.greetAllOf(19, monday))
        assertEquals(FriendInteraction.GOOD_THING, FriendInteraction.greetAllOf(20))
        // 週五傍晚仍以「週末愉快」優先。
        assertEquals(FriendInteraction.HAPPY_WEEKEND, FriendInteraction.greetAllOf(19, monday + 4))
    }

    @Test fun chatLine() {
        val line = "今天有什麼小確幸嗎？跟我說說 🌟"
        assertTrue(line in ChatQuickLines.forFriend(null, monday, 19))
        assertFalse(line in ChatQuickLines.forFriend(null, monday, 18))
    }
}
