package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BagFreeDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun julyThird() {
        assertEquals(FriendInteraction.BAG_FREE_DAY, FriendInteraction.holidayOn(d(2027, 7, 3)))
        assertEquals("我也帶好環保袋了 🛍️", FriendInteraction.mirrorLabel(FriendInteraction.BAG_FREE_DAY))
        assertTrue("今天國際無塑袋日，你帶環保袋了嗎？🛍️" in ChatQuickLines.forFriend(null, d(2027, 7, 3), 12))
    }
}
