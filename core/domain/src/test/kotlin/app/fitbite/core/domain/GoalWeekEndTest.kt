package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalWeekEndTest {
    private val sun = java.time.LocalDate.of(2026, 12, 27).toEpochDay()

    @Test fun sundayEveningOnly() {
        assertTrue(WeekGoal.isWeekEndTime(sun, 19))
        assertFalse(WeekGoal.isWeekEndTime(sun, 18))
        assertFalse(WeekGoal.isWeekEndTime(sun - 1, 20))
    }

    @Test fun notice() {
        assertEquals("「${WeekGoal.WALK.label}」陪你過了一週，有 2 位好友幫你加油。下週一再選一個吧", WeekGoal.weekEndNotice(WeekGoal.WALK, 2).second)
        assertEquals("「${WeekGoal.WALK.label}」陪你過了一週。下週一再選一個吧", WeekGoal.weekEndNotice(WeekGoal.WALK, 0).second)
    }
}
