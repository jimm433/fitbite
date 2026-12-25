package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TheatreDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun marchTwentySeventh() {
        assertEquals(FriendInteraction.THEATRE_DAY, FriendInteraction.holidayOn(d(2027, 3, 27)))
        assertEquals("一起當自己的主角 🎭", FriendInteraction.mirrorLabel(FriendInteraction.THEATRE_DAY))
        assertTrue("今天世界戲劇日，你最近有看什麼表演嗎？🎭" in ChatQuickLines.forFriend(null, d(2027, 3, 27), 12))
    }
}
