package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EyeRestChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val line = "看螢幕久了，一起看看遠方休息眼睛吧 👀"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 10))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 10))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 15))
        assertTrue(WeeklyRecap.message(3, 0, 0, eyeRests = 2).contains("提醒好友讓眼睛休息 2 次 👀"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("眼睛"))
    }
}
