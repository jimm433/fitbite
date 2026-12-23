package app.fitbite.core.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class ChatWeekGoalTest {
    @Test fun weekGoalLine() {
        val day = java.time.LocalDate.of(2026, 12, 23).toEpochDay()
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, null, weekGoal = "VEGGIES", weekGoalDay = day - 1)
        assertTrue(ChatQuickLines.forFriend(f, day, 15).contains("這週「多吃蔬菜」一起加油 🌱"))
    }
}
