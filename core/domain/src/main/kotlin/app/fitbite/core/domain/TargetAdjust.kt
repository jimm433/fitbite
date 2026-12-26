package app.fitbite.core.domain

import app.fitbite.core.model.GoalType
import app.fitbite.core.model.ProfileSettings
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 每週目標調整：比較最近 7 天和前 7 天的平均體重，看公式算的目標合不合這個人。
 *
 * 健康原則：
 * - 掉太快一定建議多吃；建議少吃則要有足夠的紀錄，且確實照目標吃了還是沒變化。
 * - 每次最多 100～150 大卡，累計最多 [MAX_OFFSET]，而且不會低於每日最低熱量。
 * - 只是建議，要使用者同意才會改。
 */
object TargetAdjust {
    const val MAX_OFFSET = 300
    private const val STEP = 100
    private const val STEP_TOO_FAST = 150
    private const val MIN_WEIGH_INS = 3
    private const val MIN_LOGGED_DAYS = 10
    const val COOLDOWN_DAYS = 7L

    data class Proposal(
        val deltaKcal: Int,
        val newKcal: Int,
        /** 每週變化（kg），負的是變輕。 */
        val kgPerWeek: Double,
        val reason: String,
    )

    /**
     * [weights] 是 (epochDay, kg)；[dailyKcal] 是每天的攝取量，沒記錄的日子不在裡面。
     * [lastDecisionDay] 是上次調整或略過的日子，一週內不再問。
     */
    fun propose(
        settings: ProfileSettings,
        currentYear: Int,
        weights: List<Pair<Long, Double>>,
        dailyKcal: Map<Long, Double>,
        today: Long,
        lastDecisionDay: Long? = null,
    ): Proposal? {
        if (settings.weightGoalRestricted) return null
        if (lastDecisionDay != null && today - lastDecisionDay < COOLDOWN_DAYS) return null
        val recent = weights.filter { it.first in today - 6..today }.map { it.second }
        val before = weights.filter { it.first in today - 13..today - 7 }.map { it.second }
        if (recent.size < MIN_WEIGH_INS || before.size < MIN_WEIGH_INS) return null
        val rate = recent.average() - before.average()
        val base = before.average()

        val target = NutritionCalculator.dailyKcalTarget(settings.toUserProfile(currentYear))
        // 今天還沒吃完，不算進平均。
        val logged = dailyKcal.filterKeys { it in today - 14 until today }.values
        val followed = logged.size >= MIN_LOGGED_DAYS && abs(logged.average() - target) <= target * 0.1

        val (delta, reason) = when (settings.goalType) {
            GoalType.LOSE -> when {
                rate < -base * 0.01 -> STEP_TOO_FAST to "掉得比建議的速度快，多吃一點比較能維持肌肉和體力"
                followed && rate > -0.1 -> -STEP to "照目標吃了兩週，體重沒什麼變化"
                else -> return null
            }
            GoalType.MAINTAIN -> when {
                rate < -0.4 -> STEP to "想維持體重，但最近一直在變輕"
                followed && rate > 0.4 -> -STEP to "想維持體重，但最近慢慢往上"
                else -> return null
            }
            GoalType.GAIN -> when {
                followed && rate < 0.05 -> STEP to "照目標吃了兩週，體重沒有增加"
                followed && rate > base * 0.005 -> -STEP to "增加得有點快，放慢一點比較不會都長成脂肪"
                else -> return null
            }
        }
        val offset = (settings.kcalOffset + delta).coerceIn(-MAX_OFFSET, MAX_OFFSET)
        val newKcal = NutritionCalculator.dailyKcalTarget(settings.copy(kcalOffset = offset).toUserProfile(currentYear))
        if ((newKcal - target) * delta <= 0) return null // 已到上限或每日最低熱量
        return Proposal(offset - settings.kcalOffset, newKcal, (rate * 10).roundToInt() / 10.0, reason)
    }

    /**
     * 連續 3 天（不含今天）吃得比每日最低熱量少，回傳這 3 天的平均。
     * 一天至少記了兩餐才算數，避免把「忘了記」當成「吃太少」。
     */
    fun lowIntake(minimumKcal: Int, dailyKcal: Map<Long, Double>, mealsPerDay: Map<Long, Int>, today: Long): Int? {
        val days = (today - 3 until today).toList()
        val kcals = days.map { d ->
            if ((mealsPerDay[d] ?: 0) < 2) return null
            dailyKcal[d]?.takeIf { it < minimumKcal } ?: return null
        }
        return kcals.average().roundToInt()
    }
}
