package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatPhoneDownTest {
    private val line = "今晚一起早點放下手機休息吧 📵"

    @Test fun lateNightOnly() {
        assertTrue(line in ChatQuickLines.forFriend(null, 4L + 7 * 3000, 22))
        assertFalse(line in ChatQuickLines.forFriend(null, 4L + 7 * 3000, 21))
        assertFalse(line in ChatQuickLines.forFriend(null, 4L + 7 * 3000, 11))
    }
}
