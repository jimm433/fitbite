package app.fitbite.core.domain

import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.Sex
import app.fitbite.core.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionCalculatorTest {

    private val woman = UserProfile(
        sex = Sex.FEMALE,
        ageYears = 30,
        heightCm = 160.0,
        weightKg = 60.0,
        activityLevel = ActivityLevel.LIGHT,
        goalType = GoalType.LOSE,
    )

    @Test
    fun bmi_isWeightOverHeightSquared() {
        assertEquals(23.44, NutritionCalculator.bmi(160.0, 60.0), 0.01)
    }

    @Test
    fun bmr_followsMifflinStJeor() {
        // 10*60 + 6.25*160 - 5*30 - 161 = 1289
        assertEquals(1_289.0, NutritionCalculator.bmr(woman), 0.001)
        // 男性同數據 +5 而非 -161
        assertEquals(1_455.0, NutritionCalculator.bmr(woman.copy(sex = Sex.MALE)), 0.001)
    }

    @Test
    fun tdee_appliesActivityFactor() {
        assertEquals(1_289.0 * 1.375, NutritionCalculator.tdee(woman), 0.001)
    }

    @Test
    fun loseTarget_neverBelowSafetyFloor() {
        val small = woman.copy(heightCm = 150.0, weightKg = 45.0, activityLevel = ActivityLevel.SEDENTARY)
        assertEquals(1_200, NutritionCalculator.dailyKcalTarget(small))
        val man = small.copy(sex = Sex.MALE)
        assertEquals(1_500, NutritionCalculator.dailyKcalTarget(man))
    }

    @Test
    fun loseTarget_deficitCappedAtOnePercentBodyWeightPerWeek() {
        // 60kg -> 每週最多 0.6kg -> 每日最多 660 kcal，低於預設 500 不受限，故赤字 500
        val tdee = NutritionCalculator.tdee(woman)
        assertEquals(tdee - 500, NutritionCalculator.dailyKcalTarget(woman).toDouble(), 1.0)

        // 40kg -> 每週最多 0.4kg -> 每日最多 440 kcal
        val light = woman.copy(weightKg = 40.0, activityLevel = ActivityLevel.VERY_ACTIVE)
        val lightTdee = NutritionCalculator.tdee(light)
        val expected = maxOf(lightTdee - 440, 1_200.0)
        assertEquals(expected, NutritionCalculator.dailyKcalTarget(light).toDouble(), 1.0)
    }

    @Test
    fun maintainAndGain_useTdee() {
        val tdee = NutritionCalculator.tdee(woman)
        assertEquals(tdee, NutritionCalculator.dailyKcalTarget(woman.copy(goalType = GoalType.MAINTAIN)).toDouble(), 1.0)
        assertEquals(tdee + 300, NutritionCalculator.dailyKcalTarget(woman.copy(goalType = GoalType.GAIN)).toDouble(), 1.0)
    }

    @Test
    fun macros_addUpToRoughlyTheKcalTarget() {
        val target = NutritionCalculator.dailyTarget(woman)
        assertEquals(96, target.proteinG) // 60kg * 1.6
        val kcalFromMacros = target.proteinG * 4 + target.carbG * 4 + target.fatG * 9
        assertTrue(kotlin.math.abs(kcalFromMacros - target.kcal) <= 10)
    }
}
