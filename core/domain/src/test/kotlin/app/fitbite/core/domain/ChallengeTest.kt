package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeTest {
    private val start = 100L
    private fun challenge(vararg members: Challenge.Member) =
        Challenge("c", Challenge.Type.LOG, start, 7, "a", members.toList())

    @Test
    fun windowAndDayNumber() {
        val c = challenge()
        assertEquals(106L, c.endDay)
        assertTrue(c.isActive(100))
        assertTrue(c.isActive(106))
        assertFalse(c.isActive(107))
        assertTrue(c.isFinished(107))
        assertEquals(3, c.dayNumber(102))
        assertEquals(7, c.dayNumber(200))
    }

    @Test
    fun progressIgnoresDaysOutsideWindow() {
        val a = Challenge.Member("a", "A", setOf(99, 100, 101, 102))
        val b = Challenge.Member("b", "B", setOf(100))
        val c = challenge(a, b)
        assertEquals(3, c.doneCount(a))
        assertEquals(4f / 14f, c.teamProgress(), 0.0001f)
    }

    @Test
    fun everyoneDone() {
        val a = Challenge.Member("a", "A", setOf(100))
        val b = Challenge.Member("b", "B", setOf(100, 101))
        assertTrue(challenge(a, b).everyoneDone(100))
        assertFalse(challenge(a, b).everyoneDone(101))
        assertFalse(challenge().everyoneDone(100))
    }

    @Test
    fun logDaysInWindow() {
        assertEquals(listOf(100L, 106L), Challenge.logDaysInWindow(setOf(99, 100, 106, 107), start, 7))
    }
}

class ThreeMealsTest {
    @org.junit.Test
    fun needsBreakfastLunchAndDinner() {
        val all = listOf(
            app.fitbite.core.model.MealType.BREAKFAST,
            app.fitbite.core.model.MealType.LUNCH,
            app.fitbite.core.model.MealType.DINNER,
        )
        org.junit.Assert.assertTrue(Challenge.threeMealsLogged(all))
        org.junit.Assert.assertTrue(Challenge.threeMealsLogged(all + app.fitbite.core.model.MealType.SNACK))
        org.junit.Assert.assertFalse(Challenge.threeMealsLogged(all.drop(1) + app.fitbite.core.model.MealType.SNACK))
        org.junit.Assert.assertFalse(Challenge.threeMealsLogged(emptyList()))
    }
}

class ChallengeNoteTest {
    @org.junit.Test
    fun cleansNote() {
        org.junit.Assert.assertEquals("一起 撐過期末週！", Challenge.cleanNote("  一起\n\n撐過期末週！ "))
        org.junit.Assert.assertEquals(Challenge.NOTE_MAX, Challenge.cleanNote("哈".repeat(100)).length)
        org.junit.Assert.assertEquals("", Challenge.cleanNote("   "))
    }
}

class ChallengeWidgetLineTest {
    @org.junit.Test
    fun widgetLine() {
        val today = 20_002L
        val c = Challenge(
            id = "c", type = Challenge.Type.WATER, startDay = 20_000L, days = 7, ownerUid = "a",
            members = listOf(
                Challenge.Member("a", "我", setOf(today)),
                Challenge.Member("b", "阿明", setOf(today)),
                Challenge.Member("c", "小美", emptySet()),
            ),
        )
        org.junit.Assert.assertEquals("一起喝水 第 3 天 · 今天 2/3 人", c.widgetLine(today))
        val all = c.copy(members = c.members.map { it.copy(doneDays = setOf(today)) })
        org.junit.Assert.assertEquals("一起喝水 第 3 天 · 今天 3/3 人 🙌", all.widgetLine(today))
    }
}

class ChallengePendingTest {
    @org.junit.Test
    fun pendingExcludesMeAndDone() {
        val today = 20_002L
        val c = Challenge(
            id = "c", type = Challenge.Type.LOG, startDay = 20_000L, days = 7, ownerUid = "a",
            members = listOf(
                Challenge.Member("a", "我", emptySet()),
                Challenge.Member("b", "阿明", setOf(today)),
                Challenge.Member("c", "小美", emptySet()),
            ),
        )
        org.junit.Assert.assertEquals(listOf("c"), c.pendingToday(today, "a").map { it.uid })
        org.junit.Assert.assertTrue(c.pendingToday(20_010L, "a").isEmpty())
    }

    @org.junit.Test
    fun stepsGoal() {
        org.junit.Assert.assertTrue(Challenge.stepsDone(6000))
        org.junit.Assert.assertFalse(Challenge.stepsDone(5999))
        org.junit.Assert.assertEquals(Challenge.Type.STEPS, Challenge.Type.fromKey("STEPS"))
    }

    @Test
    fun breakfastLogged_onlyNeedsBreakfast() {
        org.junit.Assert.assertTrue(Challenge.breakfastLogged(listOf(app.fitbite.core.model.MealType.BREAKFAST)))
        org.junit.Assert.assertFalse(Challenge.breakfastLogged(listOf(app.fitbite.core.model.MealType.LUNCH)))
        org.junit.Assert.assertEquals(Challenge.Type.BREAKFAST, Challenge.Type.fromKey("BREAKFAST"))
    }

    @Test
    fun myPendingToday_onlyWhenActiveAndNotDone() {
        val c = Challenge(
            id = "c", type = Challenge.Type.LOG, startDay = 100L, days = 7, ownerUid = "a",
            members = listOf(Challenge.Member("a", "A", setOf(100L)), Challenge.Member("b", "B", emptySet())),
        )
        org.junit.Assert.assertFalse(c.myPendingToday(100L, "a"))
        org.junit.Assert.assertTrue(c.myPendingToday(100L, "b"))
        org.junit.Assert.assertFalse(c.myPendingToday(120L, "b"))
        org.junit.Assert.assertFalse(c.myPendingToday(100L, null))
    }
}
