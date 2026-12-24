package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "今天用一句話形容會是什麼？✍️"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 22))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 12))
        assertTrue(WeeklyRecap.message(3, 0, 0, journals = 3).contains("揪好友寫一句日記 3 次 ✍️"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("日記"))
    }
}
