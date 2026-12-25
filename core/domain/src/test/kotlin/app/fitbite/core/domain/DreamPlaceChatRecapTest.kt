package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamPlaceChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "最近有想去哪裡走走嗎？🗺️"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 15))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 15))
        assertTrue(WeeklyRecap.message(3, 0, 0, places = 2).contains("跟好友聊想去的地方 2 次 🗺️"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("想去的地方"))
    }
}
