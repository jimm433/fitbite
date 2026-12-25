package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShowRecChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "最近有在追什麼劇嗎？推薦一下 🎬"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 19))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 19))
        assertTrue(WeeklyRecap.message(3, 0, 0, showRecs = 2).contains("跟好友推薦好劇 2 次 🎬"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("推薦好劇"))
    }
}
