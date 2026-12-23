package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class WeekGoalTest {
    @Test fun weekStartIsMonday() {
        val wed = LocalDate.of(2026, 12, 23)
        val start = LocalDate.ofEpochDay(WeekGoal.weekStart(wed.toEpochDay()))
        assertEquals(DayOfWeek.MONDAY, start.dayOfWeek)
        assertEquals(LocalDate.of(2026, 12, 21), start)
        val mon = LocalDate.of(2026, 12, 21).toEpochDay()
        assertEquals(mon, WeekGoal.weekStart(mon))
        assertEquals(mon, WeekGoal.weekStart(mon + 6))
    }

    @Test fun currentOnlyWithinSameWeek() {
        val mon = LocalDate.of(2026, 12, 21).toEpochDay()
        assertEquals(WeekGoal.WATER, WeekGoal.current("WATER", mon, mon + 6))
        assertNull(WeekGoal.current("WATER", mon, mon + 7))
        assertNull(WeekGoal.current("WATER", mon - 1, mon))
        assertNull(WeekGoal.current("NOPE", mon, mon))
        assertNull(WeekGoal.current(null, mon, mon))
    }

    @Test fun pausedFriendHidesGoal() {
        val day = LocalDate.of(2026, 12, 23).toEpochDay()
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, null, weekGoal = "WALK", weekGoalDay = day)
        assertEquals(WeekGoal.WALK, f.weekGoalOn(day))
        assertNull(f.copy(paused = true).weekGoalOn(day))
    }
}

class WeekGoalFeedTest {
    @Test fun feedMentionsGoalOnlyOnTheDayItWasSet() {
        val day = LocalDate.of(2026, 12, 23).toEpochDay()
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, null, weekGoal = "WATER", weekGoalDay = day)
        org.junit.Assert.assertTrue(FriendFeed.today(listOf(f), day).any { it.text.contains("小目標") })
        org.junit.Assert.assertFalse(FriendFeed.today(listOf(f), day + 1).any { it.text.contains("小目標") })
    }

    @Test fun suggestsGoalCheer() {
        val day = LocalDate.of(2026, 12, 23).toEpochDay()
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, null, weekGoal = "WATER", weekGoalDay = day)
        org.junit.Assert.assertTrue(FriendInteraction.GOAL_CHEER in FriendInteraction.suggestedFor(f, day))
        org.junit.Assert.assertTrue(f.summary(day).contains("小目標 💧 每天喝夠水"))
    }
}

class WeekGoalCheersLineTest {
    @Test fun cheersLine() {
        assertNull(WeekGoal.cheersLine(0))
        assertEquals("這週有 2 位好友幫你的小目標加油 💪", WeekGoal.cheersLine(2))
    }
}
