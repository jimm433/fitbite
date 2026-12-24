package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EveningWalkChatTest {
    @Test fun weekdayEvening() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        assertTrue("吃飽了嗎？一起出去散散步吧 🌙" in ChatQuickLines.forFriend(null, wed, 20))
        assertFalse("吃飽了嗎？一起出去散散步吧 🌙" in ChatQuickLines.forFriend(null, sat, 20))
    }
}
