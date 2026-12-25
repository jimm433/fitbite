package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MilkDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun juneFirst() {
        assertEquals(FriendInteraction.MILK_DAY, FriendInteraction.holidayOn(d(2027, 6, 1)))
        assertEquals("我也喝一杯 🥛", FriendInteraction.mirrorLabel(FriendInteraction.MILK_DAY))
        assertTrue("今天世界牛奶日，你喜歡牛奶還是豆漿？🥛" in ChatQuickLines.forFriend(null, d(2027, 6, 1), 12))
    }
}
