package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThinkingOfYouChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "午安～今天過得還好嗎？💭"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 13))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 13))
        assertTrue(WeeklyRecap.message(3, 0, 0, thinkingOfYous = 2).contains("跟好友說想到你了 2 次 💭"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("想到你"))
    }
}
