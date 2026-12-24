package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class FriendshipDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun july30() {
        assertEquals(FriendInteraction.FRIENDSHIP_DAY, FriendInteraction.holidayOn(d(2027, 7, 30)))
        assertEquals("🤝 明天就是友誼日，記得祝福好友", FriendInteraction.holidayEveLine(d(2027, 7, 29)))
        assertEquals("友誼日快樂，有你一起記錄真好 🤝", ChatQuickLines.monthLine(d(2027, 7, 30)))
        assertEquals("也祝你友誼日快樂", FriendInteraction.mirrorLabel(FriendInteraction.FRIENDSHIP_DAY))
    }
}
