package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NatureDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun julyTwentyEighth() {
        assertEquals(FriendInteraction.NATURE_DAY, FriendInteraction.holidayOn(d(2027, 7, 28)))
        assertEquals("我也去綠地走走 🌳", FriendInteraction.mirrorLabel(FriendInteraction.NATURE_DAY))
        assertTrue("今天世界自然保育日，附近有喜歡的公園或綠地嗎？🌳" in ChatQuickLines.forFriend(null, d(2027, 7, 28), 12))
    }
}
