package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoreHolidaysTest {
    private fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day).toEpochDay()

    @Test fun dates() {
        assertEquals(FriendInteraction.DRAGON_BOAT, FriendInteraction.holidayOn(d(2027, 6, 9)))
        assertEquals(FriendInteraction.MID_AUTUMN, FriendInteraction.holidayOn(d(2028, 10, 3)))
        assertNull(FriendInteraction.holidayOn(d(2027, 6, 10)))
        assertEquals("🌕", FriendInteraction.holidayEmoji(d(2027, 9, 15)))
    }

    @Test fun repliesAndLines() {
        assertEquals("也祝你端午安康", FriendInteraction.mirrorLabel(FriendInteraction.DRAGON_BOAT))
        assertEquals("今天收到 2 份中秋祝福 🌕", FriendInteraction.holidayReceivedLine(FriendInteraction.MID_AUTUMN, 2))
        assertEquals("中秋快樂，今晚一起看月亮 🌕", ChatQuickLines.monthLine(d(2027, 9, 15)))
    }
}
