package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YearRecapTest {
    private fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day).toEpochDay()

    @Test fun onlyNewYearsEveEvening() {
        assertTrue(YearRecap.shouldShow(d(2026, 12, 31), 20, 1, null))
        assertFalse(YearRecap.shouldShow(d(2026, 12, 31), 20, 1, 2026))
        assertTrue(YearRecap.shouldShow(d(2026, 12, 31), 20, 1, 2025))
        assertFalse(YearRecap.shouldShow(d(2026, 12, 31), 18, 1, null))
        assertFalse(YearRecap.shouldShow(d(2026, 12, 30), 20, 1, null))
        assertFalse(YearRecap.shouldShow(d(2026, 12, 31), 20, 0, null))
    }

    @Test fun noticeText() {
        assertEquals(
            "今年和好友 ✨" to "你有 3 位好友，送出了 42 次關心，最久的好友已經認識 120 天。明年也一起好好吃飯 🎆",
            YearRecap.notice(42, 3, 120),
        )
        assertEquals("你有 1 位好友。明年也一起好好吃飯 🎆", YearRecap.notice(0, 1, 1).second)
        assertEquals(
            "你有 2 位好友，今年有 45 天和好友一起記錄，送出了 10 次關心。明年也一起好好吃飯 🎆",
            YearRecap.notice(10, 2, 1, duoDays = 45).second,
        )
    }
}
