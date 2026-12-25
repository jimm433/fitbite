package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PolarBearDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun februaryTwentySeventh() {
        assertEquals(FriendInteraction.POLAR_BEAR_DAY, FriendInteraction.holidayOn(d(2027, 2, 27)))
        assertEquals("你也要穿暖暖 🐻‍❄️", FriendInteraction.mirrorLabel(FriendInteraction.POLAR_BEAR_DAY))
        assertTrue("今天國際北極熊日，最近天氣還冷嗎？🐻‍❄️" in ChatQuickLines.forFriend(null, d(2027, 2, 27), 12))
    }
}
