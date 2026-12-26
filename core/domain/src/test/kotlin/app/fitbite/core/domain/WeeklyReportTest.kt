package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeeklyReportTest {
    @Test fun emptyWeek() {
        val s = WeeklyReport.summarize(emptyMap(), 100, 1500)
        assertEquals(7, s.days.size)
        assertNull(s.averageKcal)
        assertEquals(0, s.loggedDays)
    }

    @Test fun averagesLoggedDaysOnly() {
        val s = WeeklyReport.summarize(mapOf(98L to 1400.0, 99L to 1600.0), 100, 1500)
        assertEquals(1500, s.averageKcal)
        assertEquals(2, s.loggedDays)
        assertEquals(94L, s.days.first().epochDay)
    }

    @Test fun inRangeExcludesTooLowAndTooHigh() {
        val s = WeeklyReport.summarize(mapOf(96L to 1000.0, 97L to 1300.0, 98L to 1500.0, 99L to 1700.0), 100, 1500)
        assertEquals(2, s.daysInRange) // 1300（86.7%）與 1500
        assertEquals(1, s.daysTooLow) // 1000
    }

    @Test fun todayNotJudgedTooLow() {
        val s = WeeklyReport.summarize(mapOf(100L to 300.0), 100, 1500)
        assertEquals(0, s.daysTooLow)
    }

    @Test fun unfinishedTodayDoesNotLowerTheAverage() {
        val days = mapOf(98L to 1400.0, 99L to 1600.0, 100L to 300.0)
        val s = WeeklyReport.summarize(days, 100, 1500)
        assertEquals(1500, s.averageKcal)
        assertEquals(3, s.loggedDays)
        assertEquals(300, WeeklyReport.summarize(mapOf(100L to 300.0), 100, 1500).averageKcal)
    }

    @Test fun pastDaysAreAllFinished() {
        val s = WeeklyReport.summarize(mapOf(99L to 1500.0, 100L to 900.0), 100, 1500, today = 120)
        assertEquals(1200, s.averageKcal)
        assertEquals(1, s.daysTooLow)
    }

    @Test fun thirtyDayWindow() {
        val s = WeeklyReport.summarize(mapOf(100L to 2000.0, 71L to 2000.0, 70L to 2000.0), endDay = 100, targetKcal = 2000, length = 30)
        assertEquals(30, s.days.size)
        assertEquals(71L, s.days.first().epochDay)
        assertEquals(2, s.loggedDays)
    }
}
