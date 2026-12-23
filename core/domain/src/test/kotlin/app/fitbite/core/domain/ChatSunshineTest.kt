package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSunshineTest {
    private val line = "午休一起出去曬曬太陽吧 🌤️"

    @Test fun weekdayNoonOnly() {
        assertTrue(line in ChatQuickLines.forFriend(null, 4L + 7 * 3000, 12))
        assertFalse(line in ChatQuickLines.forFriend(null, 2L + 7 * 3000, 12))
        assertFalse(line in ChatQuickLines.forFriend(null, 4L + 7 * 3000, 11))
    }
}
