package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WaterDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun march22() {
        assertEquals(FriendInteraction.WATER_DAY, FriendInteraction.holidayOn(d(2027, 3, 22)))
        assertEquals("💧 明天就是世界水資源日，記得祝福好友", FriendInteraction.holidayEveLine(d(2027, 3, 21)))
        assertEquals("今天是世界水資源日，你喝水了嗎 💧", ChatQuickLines.monthLine(d(2027, 3, 22)))
        assertEquals("也祝你世界水日快樂", FriendInteraction.mirrorLabel(FriendInteraction.WATER_DAY))
    }
}
