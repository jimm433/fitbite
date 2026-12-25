package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScienceDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun novemberTenth() {
        assertEquals(FriendInteraction.SCIENCE_DAY, FriendInteraction.holidayOn(d(2027, 11, 10)))
        assertEquals("一起保持好奇 🔬", FriendInteraction.mirrorLabel(FriendInteraction.SCIENCE_DAY))
        assertTrue("今天世界科學日，最近有發現什麼有趣的事嗎？🔬" in ChatQuickLines.forFriend(null, d(2027, 11, 10), 12))
    }
}
