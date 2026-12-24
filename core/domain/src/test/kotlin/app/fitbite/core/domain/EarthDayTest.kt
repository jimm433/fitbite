package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class EarthDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun april22() {
        assertEquals(FriendInteraction.EARTH_DAY, FriendInteraction.holidayOn(d(2027, 4, 22)))
        assertEquals("🌍 明天就是世界地球日，記得祝福好友", FriendInteraction.holidayEveLine(d(2027, 4, 21)))
        assertEquals("地球日快樂，今天記得帶環保杯 🌍", ChatQuickLines.monthLine(d(2027, 4, 22)))
        assertEquals("也祝你地球日快樂", FriendInteraction.mirrorLabel(FriendInteraction.EARTH_DAY))
        assertEquals("今天收到 2 份地球日祝福 🌍", FriendInteraction.holidayReceivedLine(FriendInteraction.EARTH_DAY, 2))
    }
}
