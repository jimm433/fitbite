package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HolidayReceivedLineTest {
    @Test fun lines() {
        assertEquals("今天收到 2 份聖誕祝福 🎄", FriendInteraction.holidayReceivedLine(FriendInteraction.XMAS, 2))
        assertEquals("今天收到 1 份新年祝福 🎊", FriendInteraction.holidayReceivedLine(FriendInteraction.NEW_YEAR, 1))
        assertNull(FriendInteraction.holidayReceivedLine(FriendInteraction.XMAS, 0))
        assertNull(FriendInteraction.holidayReceivedLine(null, 3))
    }
}

class HolidayEmojiTest {
    @Test fun emoji() {
        assertEquals("🎄", FriendInteraction.holidayEmoji(java.time.LocalDate.of(2026, 12, 25).toEpochDay()))
        assertEquals("🎊", FriendInteraction.holidayEmoji(java.time.LocalDate.of(2027, 1, 1).toEpochDay()))
        assertNull(FriendInteraction.holidayEmoji(java.time.LocalDate.of(2027, 1, 2).toEpochDay()))
    }
}
