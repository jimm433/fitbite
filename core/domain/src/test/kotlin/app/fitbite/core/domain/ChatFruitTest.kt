package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatFruitTest {
    private val line = "下午了，一起吃點水果吧 🍎"

    @Test fun weekendAfternoonOnly() {
        assertTrue(line in ChatQuickLines.forFriend(null, 2L + 7 * 3000, 15))
        assertFalse(line in ChatQuickLines.forFriend(null, 4L + 7 * 3000, 15))
        assertFalse(line in ChatQuickLines.forFriend(null, 4L + 7 * 3000, 11))
    }
}
