package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepBuddiesTest {
    private val day = java.time.LocalDate.of(2026, 12, 23).toEpochDay()
    private val a = FriendStatus("a", "小美", "KAKA", 1, 1, day, null, weekGoal = "SLEEP", weekGoalDay = day)
    private val b = FriendStatus("b", "阿明", "KAKA", 1, 1, day, null, weekGoal = "WATER", weekGoalDay = day)

    @Test fun onlyWhenBothSleep() {
        assertEquals(listOf("a"), WeekGoal.sleepBuddies(WeekGoal.SLEEP, listOf(a, b), day).map { it.uid })
        assertTrue(WeekGoal.sleepBuddies(WeekGoal.WATER, listOf(a, b), day).isEmpty())
        assertTrue(WeekGoal.sleepBuddies(null, listOf(a, b), day).isEmpty())
    }

    @Test fun notice() {
        assertNull(WeekGoal.sleepNotice(emptyList()))
        assertEquals("你和小美這週都想早點睡，互道個晚安吧", WeekGoal.sleepNotice(listOf("小美"))!!.second)
        assertTrue(WeekGoal.sleepNotice(listOf("小美", "阿明"))!!.second.contains("2 位"))
    }
}
