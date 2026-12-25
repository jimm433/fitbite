package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CharityDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun septemberFifth() {
        assertEquals(FriendInteraction.CHARITY_DAY, FriendInteraction.holidayOn(d(2027, 9, 5)))
        assertEquals("一起分享善意 🕊️", FriendInteraction.mirrorLabel(FriendInteraction.CHARITY_DAY))
        assertTrue("今天國際慈善日，最近有被誰溫暖到嗎？🕊️" in ChatQuickLines.forFriend(null, d(2027, 9, 5), 12))
    }
}
