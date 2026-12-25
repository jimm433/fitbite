package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalWeightTest {
    @Test
    fun rejectsGoalsOutsideHealthyRange() {
        assertTrue(GoalWeight.check(45.0, 170.0) is GoalWeight.Check.TooLow)
        assertTrue(GoalWeight.check(75.0, 170.0) is GoalWeight.Check.TooHigh)
        assertEquals(GoalWeight.Check.Ok, GoalWeight.check(62.0, 170.0))
    }

    @Test
    fun progressAndWeeksAtHealthyPace() {
        val p = GoalWeight.progress(startKg = 70.0, currentKg = 67.0, goalKg = 64.0)
        assertEquals(0.5f, p.fraction, 0.001f)
        assertEquals(6, p.weeksLeft)
        assertEquals(3.0, p.remainingKg, 0.001)
    }

    @Test
    fun wrongDirectionIsZeroAndPassingGoalIsReached() {
        assertEquals(0f, GoalWeight.progress(70.0, 71.0, 64.0).fraction, 0.001f)
        assertTrue(GoalWeight.progress(70.0, 63.5, 64.0).reached)
        assertTrue(GoalWeight.progress(55.0, 58.2, 58.0).reached)
    }

    @Test
    fun suggestedGoalTypeFollowsDirection() {
        assertEquals(app.fitbite.core.model.GoalType.LOSE, GoalWeight.suggestedGoalType(70.0, 62.0))
        assertEquals(app.fitbite.core.model.GoalType.GAIN, GoalWeight.suggestedGoalType(48.0, 52.0))
        assertEquals(app.fitbite.core.model.GoalType.MAINTAIN, GoalWeight.suggestedGoalType(60.1, 60.0))
    }
}
