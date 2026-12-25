package app.fitbite.core.domain

import kotlin.math.abs
import kotlin.math.ceil

/**
 * 目標體重：只接受落在健康 BMI 範圍內的目標，並用健康速度（每週約 0.5 kg）估算大概多久。
 */
object GoalWeight {

    /** 健康的變化速度（kg／週）。 */
    const val KG_PER_WEEK = 0.5

    sealed interface Check {
        data object Ok : Check
        data class TooLow(val minKg: Double) : Check
        data class TooHigh(val maxKg: Double) : Check
    }

    /** 目標體重必須在這個身高的健康範圍內。 */
    fun check(goalKg: Double, heightCm: Double): Check {
        val range = Bmi.healthyRange(heightCm)
        return when {
            goalKg < range.start -> Check.TooLow(range.start)
            goalKg > range.endInclusive -> Check.TooHigh(range.endInclusive)
            else -> Check.Ok
        }
    }

    data class Progress(
        /** 0～1，從設定目標時的體重走到目標的比例。 */
        val fraction: Float,
        val remainingKg: Double,
        /** 用健康速度還要幾週；已達成為 0。 */
        val weeksLeft: Int,
    ) {
        val reached: Boolean get() = weeksLeft == 0
    }

    fun progress(startKg: Double, currentKg: Double, goalKg: Double): Progress {
        val total = goalKg - startKg
        val remaining = goalKg - currentKg
        // 方向相反（例如想減卻變重）時進度算 0；跨過目標算達成。
        val reached = abs(remaining) < 0.3 || (total != 0.0 && remaining / total <= 0)
        val fraction = when {
            reached -> 1f
            total == 0.0 -> 0f
            else -> (1 - remaining / total).coerceIn(0.0, 1.0).toFloat()
        }
        val weeks = if (reached) 0 else ceil(abs(remaining) / KG_PER_WEEK).toInt()
        return Progress(fraction, if (reached) 0.0 else abs(remaining), weeks)
    }

    /**
     * 目標體重對應的每日目標：還要減就是 LOSE、還要增就是 GAIN、已達成就 MAINTAIN。
     * 用來提醒「每日目標」和「目標體重」方向不一致的情況。
     */
    fun suggestedGoalType(currentKg: Double, goalKg: Double): app.fitbite.core.model.GoalType = when {
        abs(goalKg - currentKg) < 0.3 -> app.fitbite.core.model.GoalType.MAINTAIN
        goalKg < currentKg -> app.fitbite.core.model.GoalType.LOSE
        else -> app.fitbite.core.model.GoalType.GAIN
    }
}
