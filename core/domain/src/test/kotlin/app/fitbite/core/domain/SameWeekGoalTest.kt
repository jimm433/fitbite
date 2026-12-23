package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SameWeekGoalTest {
    private val day = java.time.LocalDate.of(2026, 12, 23).toEpochDay()
    private val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, null, weekGoal = "WATER", weekGoalDay = day - 1)

    @Test fun sameGoalHighlightedAllWeek() {
        val item = FriendFeed.today(listOf(f), day, myWeekGoal = WeekGoal.WATER).first { it.text.contains("小目標") }
        assertTrue(item.text.contains("跟你一樣"))
        assertTrue(item.highlight)
    }

    @Test fun differentGoalSilentAfterSetDay() {
        assertFalse(FriendFeed.today(listOf(f), day, myWeekGoal = WeekGoal.WALK).any { it.text.contains("小目標") })
    }
}
