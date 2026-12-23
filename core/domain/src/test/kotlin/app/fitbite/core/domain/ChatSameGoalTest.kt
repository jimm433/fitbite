package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSameGoalTest {
    private val day = java.time.LocalDate.of(2026, 12, 23).toEpochDay()
    private val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, null, weekGoal = "WALK", weekGoalDay = day)

    @Test fun sameGoalLine() {
        val lines = ChatQuickLines.forFriend(f, day, 15, myWeekGoal = WeekGoal.WALK)
        assertTrue(lines.any { it.startsWith("我們這週都選了") })
        assertFalse(lines.any { it.startsWith("這週「") })
    }

    @Test fun differentGoalKeepsCheer() {
        val lines = ChatQuickLines.forFriend(f, day, 15, myWeekGoal = WeekGoal.WATER)
        assertTrue(lines.any { it.startsWith("這週「") })
    }
}
