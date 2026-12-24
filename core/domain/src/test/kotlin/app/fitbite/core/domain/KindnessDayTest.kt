package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class KindnessDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun nov13() {
        assertEquals(FriendInteraction.KINDNESS_DAY, FriendInteraction.holidayOn(d(2027, 11, 13)))
        assertEquals("今天世界善待日，也對自己好一點 🌼", ChatQuickLines.monthLine(d(2027, 11, 13)))
        assertEquals("你也對自己溫柔一點 🌼", FriendInteraction.mirrorLabel(FriendInteraction.KINDNESS_DAY))
    }
}
