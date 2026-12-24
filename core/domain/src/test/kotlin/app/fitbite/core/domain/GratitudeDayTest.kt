package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GratitudeDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun septemberTwentyFirst() {
        assertEquals(FriendInteraction.GRATITUDE_DAY, FriendInteraction.holidayOn(d(2027, 9, 21)))
        assertEquals("我也謝謝你 🙏", FriendInteraction.mirrorLabel(FriendInteraction.GRATITUDE_DAY))
        assertTrue("今天世界感恩日，謝謝你一直在 🙏" in ChatQuickLines.forFriend(null, d(2027, 9, 21), 12))
    }
}
