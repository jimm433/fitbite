package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DuoStreakTest {
    private val today = 20_000L

    @Test
    fun countsRunEndingTodayOrYesterday() {
        assertEquals(3, DuoStreak.of(setOf(today, today - 1, today - 2, today - 5), today))
        assertEquals(2, DuoStreak.of(setOf(today - 1, today - 2), today))
        assertEquals(0, DuoStreak.of(setOf(today - 2), today))
    }

    @Test
    fun labelsFromTwoDays() {
        assertNull(DuoStreak.label(1))
        assertEquals("你們一起記錄 4 天 🤝", DuoStreak.label(4))
    }

    @Test
    fun milestones() {
        org.junit.Assert.assertTrue(DuoStreak.isMilestone(7))
        org.junit.Assert.assertFalse(DuoStreak.isMilestone(8))
    }

    @Test
    fun week_andLine() {
        val week = DuoStreak.week(setOf(94L, 96L, 100L), 100L)
        org.junit.Assert.assertEquals(listOf(true, false, true, false, false, false, true), week)
        org.junit.Assert.assertEquals("這 7 天一起記錄 ●○●○○○● 3/7", DuoStreak.weekLine(week))
        org.junit.Assert.assertNull(DuoStreak.weekLine(List(7) { false }))
    }
}
