package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HometownChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "最近有沒有特別想念的家鄉味呢？🏡"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 18))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 18))
        assertTrue(WeeklyRecap.message(3, 0, 0, hometowns = 2).contains("跟好友聊家鄉味 2 次 🏡"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("家鄉味"))
    }
}
