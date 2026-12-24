package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SmileDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun firstFridayOfOctober() {
        // 2027/10/1 是週五。
        assertEquals(FriendInteraction.SMILE_DAY, FriendInteraction.holidayOn(d(2027, 10, 1)))
        assertNotEquals(FriendInteraction.SMILE_DAY, FriendInteraction.holidayOn(d(2027, 10, 8)))
        assertNotEquals(FriendInteraction.SMILE_DAY, FriendInteraction.holidayOn(d(2027, 10, 2)))
        assertEquals("今天世界微笑日，送你一個微笑 🙂", ChatQuickLines.monthLine(d(2027, 10, 1)))
        assertEquals("也回你一個微笑 🙂", FriendInteraction.mirrorLabel(FriendInteraction.SMILE_DAY))
    }
}
