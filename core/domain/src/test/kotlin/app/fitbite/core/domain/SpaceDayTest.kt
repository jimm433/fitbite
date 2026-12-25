package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpaceDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun aprilTwelfth() {
        assertEquals(FriendInteraction.SPACE_DAY, FriendInteraction.holidayOn(d(2027, 4, 12)))
        assertEquals("一起看看天空 🚀", FriendInteraction.mirrorLabel(FriendInteraction.SPACE_DAY))
        assertTrue("今天國際太空日，你想去太空看看嗎？🚀" in ChatQuickLines.forFriend(null, d(2027, 4, 12), 12))
    }
}
