package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LionDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun augustTenth() {
        assertEquals(FriendInteraction.LION_DAY, FriendInteraction.holidayOn(d(2027, 8, 10)))
        assertEquals("一起勇敢一點 🦁", FriendInteraction.mirrorLabel(FriendInteraction.LION_DAY))
        assertTrue("今天世界獅子日，最近有什麼勇敢的小事嗎？🦁" in ChatQuickLines.forFriend(null, d(2027, 8, 10), 12))
    }
}
