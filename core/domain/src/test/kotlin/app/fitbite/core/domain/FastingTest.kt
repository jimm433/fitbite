package app.fitbite.core.domain

import app.fitbite.core.domain.Fasting.Answers
import app.fitbite.core.domain.Fasting.Body
import app.fitbite.core.domain.Fasting.Breakfast
import app.fitbite.core.domain.Fasting.Condition
import app.fitbite.core.domain.Fasting.Experience
import app.fitbite.core.domain.Fasting.LateNight
import app.fitbite.core.domain.Fasting.Phase
import app.fitbite.core.domain.Fasting.Plan
import app.fitbite.core.domain.Fasting.Shift
import app.fitbite.core.model.MealType.BREAKFAST
import app.fitbite.core.model.MealType.DINNER
import app.fitbite.core.model.MealType.LUNCH
import app.fitbite.core.model.MealType.SNACK
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class FastingTest {
    private val adult = Body(30, 23.0, restricted = false, gaining = false)
    private val skipper = Answers(breakfast = Breakfast.NEVER, experience = Experience.USED)
    private fun at(hour: Int, minute: Int = 0, day: Int = 4) = LocalDateTime.of(2027, 1, day, hour, minute)
    private fun label(a: Answers, b: Body = adult) = Fasting.advise(a, b).plan?.let { "${it.fastHours} ${it.label}" }

    @Test fun picksByHabit() {
        assertEquals("12 08:00–20:00", label(Answers()))
        assertEquals("14 09:00–19:00", label(Answers(lateNight = LateNight.OFTEN)))
        assertEquals("14 10:00–20:00", label(Answers(lateNight = LateNight.SOMETIMES, breakfast = Breakfast.SOMETIMES)))
        assertEquals("16 12:00–20:00", label(skipper))
        assertEquals("14 10:00–20:00", label(skipper.copy(experience = Experience.NEW)))
        assertEquals("14 10:00–20:00", label(skipper.copy(lateNight = LateNight.OFTEN)))
        assertEquals("12 08:00–20:00", label(skipper.copy(shift = Shift.ROTATING)))
        assertEquals("12 17:00–05:00", label(Answers(wake = 16 * 60, sleep = 8 * 60, shift = Shift.NIGHT)))
    }

    @Test fun someBodiesShouldNotFast() {
        listOf(
            adult.copy(ageYears = 17) to skipper,
            adult.copy(restricted = true) to skipper,
            adult.copy(bmi = 18.0) to skipper,
            adult to skipper.copy(conditions = setOf(Condition.PREGNANT)),
            adult to skipper.copy(conditions = setOf(Condition.EATING_DISORDER, Condition.DIABETES)),
        ).forEach { (body, answers) ->
            val advice = Fasting.advise(answers, body)
            assertNull(advice.plan)
            assertEquals(advice.block!!.reason, advice.reasons.single())
        }
        assertEquals(listOf(8 * 60, 12 * 60 + 30, 18 * 60 + 30), Fasting.regularMeals(Answers()).map { it.minute })
    }

    @Test fun riskyBodiesStayAtTwelveHours() {
        listOf(Condition.DIABETES, Condition.CHRONIC, Condition.MEDICINE).forEach {
            val advice = Fasting.advise(skipper.copy(conditions = setOf(it)), adult)
            assertTrue(advice.askDoctor)
            assertEquals(12 to 12, advice.plan!!.fastHours to advice.maxHours)
        }
        assertEquals(12, Fasting.advise(skipper, adult.copy(ageYears = 65)).maxHours)
        assertEquals(12, Fasting.advise(skipper, adult.copy(gaining = true)).maxHours)
        assertFalse(Fasting.advise(skipper, adult).askDoctor)
    }

    /** 每種作息都排得出來，最後一餐不會落在睡覺時間。 */
    @Test fun everyScheduleFits() {
        for (wake in 0 until Fasting.DAY step 30) for (awake in 15 * 60..19 * 60 step 30) for (hours in Fasting.HOURS) {
            val a = Answers(wake = wake, sleep = (wake + awake) % Fasting.DAY)
            val open = (Fasting.openFor(hours, a) - wake).mod(Fasting.DAY)
            assertTrue("$wake $awake $hours", open + Fasting.DAY - hours * 60 <= awake)
        }
    }

    @Test fun clockRunsAcrossMidnight() {
        val plan = Plan(16, 12 * 60)
        Fasting.now(plan, at(16, 40)).let {
            assertEquals(Triple(Phase.EATING, 200, at(20)), Triple(it.phase, it.minutesLeft, it.until))
        }
        assertEquals(Phase.FASTING, Fasting.now(plan, at(20)).phase)
        Fasting.now(plan, at(23)).let { assertEquals(Triple(Phase.FASTING, 780, at(12, day = 5)), Triple(it.phase, it.minutesLeft, it.until)) }
        assertEquals(Phase.EATING, Fasting.now(plan, at(12)).phase)
        val night = Plan(12, 17 * 60)
        assertEquals(Phase.EATING to 120, Fasting.now(night, at(3)).let { it.phase to it.minutesLeft })
        assertEquals(Phase.FASTING, Fasting.now(night, at(5)).phase)
    }

    @Test fun restingLastsUntilTheNextOpening() {
        val plan = Plan(16, 12 * 60)
        val rest = Fasting.now(plan, at(22)).nextOpen
        assertEquals(Phase.RESTING, Fasting.now(plan, at(8, day = 5), rest).phase)
        assertEquals(Phase.EATING, Fasting.now(plan, at(12, day = 5), rest).phase)
        // 還在吃的時候就說今晚不斷食。
        val early = Fasting.now(plan, at(13)).nextOpen
        assertEquals(at(12, day = 5), early)
        assertEquals(Phase.RESTING, Fasting.now(plan, at(21), early).phase)
    }

    @Test fun nextMealFollowsTheWindow() {
        val plan = Plan(16, 12 * 60)
        fun ahead(t: LocalDateTime, vararg logged: app.fitbite.core.model.MealType) = Fasting.mealsAhead(Fasting.now(plan, t), t, logged.toSet(), startHour = 0)
        assertEquals(listOf(LUNCH, DINNER), ahead(at(9)))
        assertEquals(listOf(LUNCH, DINNER), ahead(at(12, 30)))
        assertEquals(listOf(DINNER), ahead(at(13), LUNCH, SNACK))
        assertEquals(listOf(DINNER), ahead(at(16)))
        assertEquals(emptyList<Any>(), ahead(at(21)))
        assertEquals(listOf(LUNCH, DINNER), ahead(at(1)))
        assertNull(Fasting.mealsAhead(Fasting.now(plan, at(9), at(12)), at(9), emptySet()))
        val twelve = Plan(12, 8 * 60)
        assertEquals(listOf(BREAKFAST, LUNCH, DINNER), Fasting.mealsAhead(Fasting.now(twelve, at(8, 30)), at(8, 30), emptySet()))
        assertEquals(listOf(8 * 60, 12 * 60 + 30, 18 * 60 + 30), twelve.meals.map { it.minute })
        // 夜班設定下午開始一天：凌晨還算同一天，最後時間過了就等下一次。
        val night = Plan(12, 17 * 60)
        assertEquals(listOf(DINNER), Fasting.mealsAhead(Fasting.now(night, at(2)), at(2), setOf(BREAKFAST, LUNCH), startHour = 14))
        assertEquals(emptyList<Any>(), Fasting.mealsAhead(Fasting.now(night, at(6)), at(6), emptySet(), startHour = 14))
    }

    /** 一天兩餐時，一餐的份量放寬，整天才吃得夠。 */
    @Test fun twoMealsAreBigger() {
        val plan = NextMeal.plan(emptyList(), 1_850, 90, hour = 9, fastingMeals = listOf(LUNCH, DINNER), twoMeals = true)
        assertEquals(LUNCH to 900, plan.meal to plan.mealBudgetKcal)
        assertTrue(NextMeal.plan(emptyList(), 300, 0, hour = 9, fastingMeals = emptyList()).light)
    }

    @Test fun remindsAtOpeningAndAnHourBeforeClosing() {
        val plan = Plan(16, 12 * 60)
        assertEquals(at(12) to Fasting.Event.OPEN, Fasting.nextEvent(plan, at(8)))
        assertEquals(at(19) to Fasting.Event.CLOSING, Fasting.nextEvent(plan, at(12)))
        assertEquals(at(12, day = 5) to Fasting.Event.OPEN, Fasting.nextEvent(plan, at(19, 5)))
    }

    @Test fun answersSurviveSaving() {
        val a = skipper.copy(wake = 390, conditions = setOf(Condition.DIABETES, Condition.MEDICINE))
        assertEquals(a, Answers.decode(a.encode()))
        assertEquals(Answers(), Answers.decode(Answers().encode()))
        assertNull(Answers.decode("7|壞掉"))
        assertNull(Answers.decode(null))
    }

    @Test fun durationsReadNaturally() {
        assertEquals(listOf("45 分鐘", "2 小時", "3 小時 20 分"), listOf(45, 120, 200).map(Fasting::duration))
    }
}
