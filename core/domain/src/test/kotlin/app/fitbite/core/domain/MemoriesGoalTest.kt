package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoriesGoalTest {
    @Test fun goalLine() {
        assertNull(FriendMemories.goalLine(null, WeekGoal.WATER))
        assertEquals("🌱 這週你們的小目標都是「💧 每天喝夠水」", FriendMemories.goalLine(WeekGoal.WATER, WeekGoal.WATER))
        assertEquals("🌱 這週的小目標：😴 早點睡", FriendMemories.goalLine(WeekGoal.SLEEP, WeekGoal.WATER))
    }

    @Test fun inLines() {
        val today = 20000L
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, today, null, weekGoal = "SLEEP", weekGoalDay = today)
        val lines = FriendMemories.lines(f, today, emptySet(), myWeekGoal = WeekGoal.SLEEP)
        assertTrue(lines.any { it.startsWith("🌱 這週你們的小目標都是") })
    }
}
