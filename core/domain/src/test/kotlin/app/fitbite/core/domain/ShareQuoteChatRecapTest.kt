package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareQuoteChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "最近有讀到什麼喜歡的句子嗎？🔖"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 16))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 16))
        assertTrue(WeeklyRecap.message(3, 0, 0, quotesShared = 2).contains("跟好友分享喜歡的話 2 次 🔖"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("喜歡的話"))
    }
}
