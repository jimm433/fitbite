package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SightDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun secondThursdayOfOctober() {
        // 2027/10/14 是 10 月第二個週四；10/7 是第一個週四。
        assertEquals(FriendInteraction.SIGHT_DAY, FriendInteraction.holidayOn(d(2027, 10, 14)))
        assertNotEquals(FriendInteraction.SIGHT_DAY, FriendInteraction.holidayOn(d(2027, 10, 7)))
        assertNotEquals(FriendInteraction.SIGHT_DAY, FriendInteraction.holidayOn(d(2027, 10, 15)))
        assertEquals("今天世界視覺日，記得讓眼睛休息一下 👓", ChatQuickLines.monthLine(d(2027, 10, 14)))
        assertEquals("你也要好好照顧眼睛 👓", FriendInteraction.mirrorLabel(FriendInteraction.SIGHT_DAY))
    }
}
