package app.fitbite.core.domain

import app.fitbite.core.model.GoalType
import app.fitbite.core.model.NutritionTarget
import app.fitbite.core.model.Sex
import app.fitbite.core.model.UserProfile
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 熱量與營養素目標計算。
 *
 * 健康安全規則（見 PRD「健康安全原則」）：
 * - 每日熱量下限：女性 1,200 kcal、男性 1,500 kcal。
 * - 減重速度上限：每週不超過目前體重的 1%。
 */
object NutritionCalculator {

    /** 1 公斤體脂約等於 7,700 kcal。 */
    private const val KCAL_PER_KG_FAT = 7_700.0

    /** 一般減重時每日最多赤字。 */
    private const val DEFAULT_DAILY_DEFICIT = 500.0

    /** 增重時每日盈餘。 */
    private const val DAILY_SURPLUS = 300.0

    /** 脂肪占總熱量比例。 */
    private const val FAT_RATIO = 0.25

    fun bmi(heightCm: Double, weightKg: Double): Double {
        require(heightCm > 0 && weightKg > 0) { "身高與體重必須大於 0" }
        val heightM = heightCm / 100.0
        return weightKg / (heightM * heightM)
    }

    /** 基礎代謝率，Mifflin-St Jeor 公式。 */
    fun bmr(profile: UserProfile): Double {
        val base = 10.0 * profile.weightKg + 6.25 * profile.heightCm - 5.0 * profile.ageYears
        return when (profile.sex) {
            Sex.MALE -> base + 5.0
            Sex.FEMALE -> base - 161.0
        }
    }

    /** 每日總消耗熱量。 */
    fun tdee(profile: UserProfile): Double = bmr(profile) * profile.activityLevel.factor

    /** 依性別的每日最低熱量。 */
    fun minimumKcal(sex: Sex): Int = when (sex) {
        Sex.MALE -> 1_500
        Sex.FEMALE -> 1_200
    }

    /** 每日熱量目標，已套用安全下限與減重速度上限。 */
    fun dailyKcalTarget(profile: UserProfile): Int {
        val tdee = tdee(profile)
        val maxDailyDeficit = profile.weightKg * 0.01 * KCAL_PER_KG_FAT / 7.0
        val planned = when (profile.goalType) {
            GoalType.LOSE -> tdee - min(DEFAULT_DAILY_DEFICIT, maxDailyDeficit)
            GoalType.MAINTAIN -> tdee
            GoalType.GAIN -> tdee + DAILY_SURPLUS
        }
        // 微調後仍不能超過減重速度上限。
        val target = max(planned + profile.kcalOffset, tdee - maxDailyDeficit)
        return max(target.roundToInt(), minimumKcal(profile.sex))
    }

    /** 每日熱量與三大營養素目標。 */
    fun dailyTarget(profile: UserProfile): NutritionTarget {
        val kcal = dailyKcalTarget(profile)
        val proteinPerKg = if (profile.goalType == GoalType.MAINTAIN) 1.2 else 1.6
        val proteinG = (profile.weightKg * proteinPerKg).roundToInt()
        val fatG = (kcal * FAT_RATIO / 9.0).roundToInt()
        val carbG = max(0, ((kcal - proteinG * 4 - fatG * 9) / 4.0).roundToInt())
        return NutritionTarget(kcal = kcal, proteinG = proteinG, carbG = carbG, fatG = fatG)
    }
}
