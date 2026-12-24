package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class HeartDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun sept29() {
        assertEquals(FriendInteraction.HEART_DAY, FriendInteraction.holidayOn(d(2027, 9, 29)))
        assertEquals(FriendInteraction.TEACHERS_DAY, FriendInteraction.holidayOn(d(2027, 9, 28)))
        assertEquals("今天世界心臟日，一起出去走走吧 ❤️", ChatQuickLines.monthLine(d(2027, 9, 29)))
        assertEquals("你也要好好照顧心臟 ❤️", FriendInteraction.mirrorLabel(FriendInteraction.HEART_DAY))
    }
}
