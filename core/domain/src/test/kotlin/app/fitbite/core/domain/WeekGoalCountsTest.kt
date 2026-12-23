package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WeekGoalCountsTest {
    @Test fun countsIgnoreMissing() {
        val c = WeekGoal.counts(listOf(WeekGoal.WATER, null, WeekGoal.WATER, WeekGoal.SLEEP))
        assertEquals(2, c[WeekGoal.WATER])
        assertEquals(1, c[WeekGoal.SLEEP])
        assertEquals(null, c[WeekGoal.WALK])
    }

    @Test fun chipLabel() {
        assertEquals(WeekGoal.WALK.text, WeekGoal.chipLabel(WeekGoal.WALK, 0))
        assertEquals("${WeekGoal.WALK.text} · 3", WeekGoal.chipLabel(WeekGoal.WALK, 3))
    }
}
