package app.fitbite.core.domain

import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.ProfileSettings
import app.fitbite.core.model.Sex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetAdjustTest {
    private val today = 1000L
    private val man = ProfileSettings(Sex.MALE, 1990, 178.0, 85.0, ActivityLevel.MODERATE, GoalType.LOSE, false)
    private val target = NutritionCalculator.dailyKcalTarget(man.toUserProfile(2026))

    private fun weights(before: Double, recent: Double) =
        (7L..13L step 2).map { today - it to before } + (0L..6L step 2).map { today - it to recent }

    private fun eaten(kcal: Int) = (1L..12L).associate { today - it to kcal.toDouble() }

    private fun propose(
        s: ProfileSettings = man,
        w: List<Pair<Long, Double>>,
        kcal: Map<Long, Double> = eaten(target),
        last: Long? = null,
    ) = TargetAdjust.propose(s, 2026, w, kcal, today, last)

    @Test fun plateauWithGoodRecordsLowersALittle() {
        val p = propose(w = weights(85.0, 85.0))!!
        assertEquals(-100, p.deltaKcal)
        assertEquals(target - 100, p.newKcal)
    }

    @Test fun plateauWithoutRecordsSaysNothing() {
        assertNull(propose(w = weights(85.0, 85.0), kcal = emptyMap()))
        assertNull(propose(w = weights(85.0, 85.0), kcal = eaten(target + 600)))
    }

    @Test fun losingTooFastAlwaysMeansEatMore() {
        val p = propose(w = weights(85.0, 83.8), kcal = emptyMap())!!
        assertEquals(150, p.deltaKcal)
        assertTrue(p.newKcal > target)
    }

    @Test fun goodPaceAndMissingWeighInsSayNothing() {
        assertNull(propose(w = weights(85.0, 84.5)))
        assertNull(propose(w = listOf(today to 85.0, today - 10 to 85.0)))
    }

    @Test fun cooldownRestrictedAndCap() {
        assertNull(propose(w = weights(85.0, 85.0), last = today - 3))
        assertNotNull(propose(w = weights(85.0, 85.0), last = today - 7))
        assertNull(propose(man.copy(weightGoalRestricted = true), weights(85.0, 83.0)))
        assertNull(propose(man.copy(kcalOffset = 300), weights(85.0, 83.8)))
    }

    @Test fun neverBelowMinimum() {
        val small = ProfileSettings(Sex.FEMALE, 1960, 150.0, 45.0, ActivityLevel.SEDENTARY, GoalType.LOSE, false)
        assertEquals(1200, NutritionCalculator.dailyKcalTarget(small.copy(kcalOffset = -300).toUserProfile(2026)))
        assertNull(propose(small, weights(45.0, 45.0), eaten(1200)))
    }

    @Test fun lowIntakeNeedsThreeFullDays() {
        val kcal = mapOf(997L to 900.0, 998L to 1000.0, 999L to 950.0)
        val meals = mapOf(997L to 3, 998L to 2, 999L to 2)
        assertEquals(950, TargetAdjust.lowIntake(1200, kcal, meals, today))
        assertNull(TargetAdjust.lowIntake(1200, kcal, meals + (998L to 1), today))
        assertNull(TargetAdjust.lowIntake(1200, kcal + (999L to 1300.0), meals, today))
        assertNull(TargetAdjust.lowIntake(1200, kcal - 999L, meals, today))
    }
}
