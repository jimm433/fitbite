package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WinterSolsticeTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun solsticeDays() {
        assertEquals(FriendInteraction.WINTER_SOLSTICE, FriendInteraction.holidayOn(d(2027, 12, 22)))
        assertEquals(FriendInteraction.WINTER_SOLSTICE, FriendInteraction.holidayOn(d(2028, 12, 21)))
        assertNull(FriendInteraction.holidayOn(d(2028, 12, 22)))
        assertEquals("🥣", FriendInteraction.holidayEmoji(d(2027, 12, 22)))
        assertEquals("🥣 明天就是冬至，記得祝福好友", FriendInteraction.holidayEveLine(d(2027, 12, 21)))
        assertEquals("也祝你冬至快樂", FriendInteraction.mirrorLabel(FriendInteraction.WINTER_SOLSTICE))
        assertEquals("冬至快樂，今天吃湯圓了嗎 🥣", ChatQuickLines.monthLine(d(2027, 12, 22)))
        assertEquals("今天收到 2 份冬至祝福 🥣", FriendInteraction.holidayReceivedLine(FriendInteraction.WINTER_SOLSTICE, 2))
    }
}
