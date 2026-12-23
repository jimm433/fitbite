package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FriendSortWeekGoalTest {
    @Test fun goalsFirstGrouped() {
        val day = java.time.LocalDate.of(2026, 12, 23).toEpochDay()
        val a = FriendStatus("a", "A", "KAKA", 1, 1, day, null)
        val b = FriendStatus("b", "B", "KAKA", 1, 1, day, null, weekGoal = "SLEEP", weekGoalDay = day)
        val c = FriendStatus("c", "C", "KAKA", 1, 1, day, null, weekGoal = "WATER", weekGoalDay = day)
        val d = FriendStatus("d", "D", "KAKA", 1, 1, day, null, weekGoal = "WATER", weekGoalDay = day - 7)
        assertEquals(listOf("c", "b", "a", "d"), FriendSort.WEEK_GOAL.apply(listOf(a, b, c, d), day).map { it.uid })
    }
}
