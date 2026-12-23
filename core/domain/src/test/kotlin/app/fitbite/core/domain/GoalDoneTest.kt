package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalDoneTest {
    private val day = java.time.LocalDate.of(2026, 12, 23).toEpochDay()

    @Test fun waterGoalDoneShowsCheck() {
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, day, weekGoal = "WATER", weekGoalDay = day)
        assertTrue(f.goalDoneOn(day))
        assertTrue(f.summary(day).contains("每天喝夠水 ✓"))
    }

    @Test fun otherGoalsNotGuessed() {
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, day, weekGoal = "SLEEP", weekGoalDay = day)
        assertFalse(f.goalDoneOn(day))
        val g = FriendStatus("u", "小美", "KAKA", 1, 1, day, null, weekGoal = "WATER", weekGoalDay = day)
        assertFalse(g.goalDoneOn(day))
    }
}
