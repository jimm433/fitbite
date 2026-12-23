package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HolidayEveLineTest {
    private fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day).toEpochDay()

    @Test fun eves() {
        assertEquals("🎄 明天就是平安夜，記得祝福好友", FriendInteraction.holidayEveLine(d(2026, 12, 23)))
        assertNull(FriendInteraction.holidayEveLine(d(2026, 12, 24)))
        assertEquals("🎊 明天就是跨年夜，記得祝福好友", FriendInteraction.holidayEveLine(d(2026, 12, 30)))
        assertEquals("🌕 明天就是中秋節，記得祝福好友", FriendInteraction.holidayEveLine(d(2027, 9, 14)))
        assertEquals("🧧 明天就是除夕，記得祝福好友", FriendInteraction.holidayEveLine(d(2027, 2, 4)))
        assertNull(FriendInteraction.holidayEveLine(d(2027, 3, 1)))
    }
}
