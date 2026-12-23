package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekGoalNudgeTest {
    private val mon = java.time.LocalDate.of(2026, 12, 21).toEpochDay()

    @Test fun mondayMorningOnce() {
        assertTrue(WeekGoal.shouldNudge(mon, 9, false, 1, null))
        assertFalse(WeekGoal.shouldNudge(mon, 9, false, 1, mon))
        assertFalse(WeekGoal.shouldNudge(mon + 1, 9, false, 1, null))
        assertFalse(WeekGoal.shouldNudge(mon, 8, false, 1, null))
        assertFalse(WeekGoal.shouldNudge(mon, 12, false, 1, null))
    }

    @Test fun skipWithGoalOrNoFriends() {
        assertFalse(WeekGoal.shouldNudge(mon, 10, true, 1, null))
        assertFalse(WeekGoal.shouldNudge(mon, 10, false, 0, null))
    }
}
