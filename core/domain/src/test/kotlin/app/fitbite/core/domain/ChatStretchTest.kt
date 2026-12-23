package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatStretchTest {
    private val line = "坐好久了，一起起來動一動吧 🙆"

    @Test fun weekdayAfternoonOnly() {
        assertTrue(line in ChatQuickLines.forFriend(null, 4L + 7 * 3000, 15))
        assertFalse(line in ChatQuickLines.forFriend(null, 2L + 7 * 3000, 15))
        assertFalse(line in ChatQuickLines.forFriend(null, 4L + 7 * 3000, 11))
    }
}
