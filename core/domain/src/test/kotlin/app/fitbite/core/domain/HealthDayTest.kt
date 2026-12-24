package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class HealthDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun april7() {
        assertEquals(FriendInteraction.HEALTH_DAY, FriendInteraction.holidayOn(d(2027, 4, 7)))
        assertEquals("💚 明天就是世界衛生日，記得祝福好友", FriendInteraction.holidayEveLine(d(2027, 4, 6)))
        assertEquals("今天是世界衛生日，記得好好吃飯、早點休息 💚", ChatQuickLines.monthLine(d(2027, 4, 7)))
        assertEquals("你也要好好照顧自己 💚", FriendInteraction.mirrorLabel(FriendInteraction.HEALTH_DAY))
    }
}
