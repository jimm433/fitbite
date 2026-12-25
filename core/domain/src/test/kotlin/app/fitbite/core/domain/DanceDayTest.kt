package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DanceDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun aprilTwentyNinth() {
        assertEquals(FriendInteraction.DANCE_DAY, FriendInteraction.holidayOn(d(2027, 4, 29)))
        assertEquals("我也跟著音樂動起來了 💃", FriendInteraction.mirrorLabel(FriendInteraction.DANCE_DAY))
        assertTrue("今天國際舞蹈日，最近有聽到想跳舞的歌嗎？💃" in ChatQuickLines.forFriend(null, d(2027, 4, 29), 12))
    }
}
