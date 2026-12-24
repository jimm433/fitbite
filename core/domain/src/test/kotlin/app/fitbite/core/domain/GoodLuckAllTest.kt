package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoodLuckAllTest {
    private fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day).toEpochDay()

    @Test fun extraButton() {
        // 2027/3/1 是週一、不是冬天。
        assertEquals(FriendInteraction.GOOD_LUCK, FriendInteraction.extraGreetAllOf(8, d(2027, 3, 1)))
        assertNull(FriendInteraction.extraGreetAllOf(8, d(2027, 3, 6)))
        // 冬天早上仍是穿暖一點。
        assertEquals(FriendInteraction.WARM_UP, FriendInteraction.extraGreetAllOf(8, d(2027, 1, 4)))
        assertEquals("祝大家今天順利 🍀（2 位）", FriendInteraction.extraGreetAllText(FriendInteraction.GOOD_LUCK, 2))
    }
}
