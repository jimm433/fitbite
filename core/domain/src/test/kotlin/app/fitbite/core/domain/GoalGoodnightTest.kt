package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalGoodnightTest {
    private val day = java.time.LocalDate.of(2026, 12, 23).toEpochDay()

    @Test fun sleepGoalAllowsGoodnightAtEight() {
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, null, weekGoal = "SLEEP", weekGoalDay = day)
        assertTrue(FriendInteraction.GOODNIGHT in FriendInteraction.suggestedFor(f, day, 20))
        assertFalse(FriendInteraction.GOODNIGHT in FriendInteraction.suggestedFor(f, day, 18))
    }

    @Test fun otherGoalWaitsForNine() {
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, null, weekGoal = "WATER", weekGoalDay = day)
        assertFalse(FriendInteraction.GOODNIGHT in FriendInteraction.suggestedFor(f, day, 20))
    }
}
