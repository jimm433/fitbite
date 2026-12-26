package app.fitbite.core.domain

import kotlin.math.roundToInt

/** 報表的喝水與步數平均，只算有資料的日子。 */
object HabitReport {
    data class Summary(
        val waterAverageMl: Int?,
        val waterGoalDays: Int,
        val stepsAverage: Int?,
        val stepsBest: Int?,
    ) {
        val isEmpty: Boolean get() = waterAverageMl == null && stepsAverage == null
    }

    fun of(waterByDay: Map<Long, Int>, waterGoalMl: Int, stepsByDay: Map<Long, Long>): Summary {
        val water = waterByDay.values.filter { it > 0 }
        val steps = stepsByDay.values.filter { it > 0 }
        return Summary(
            waterAverageMl = water.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
            waterGoalDays = water.count { it >= waterGoalMl },
            stepsAverage = steps.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
            stepsBest = steps.maxOrNull()?.toInt(),
        )
    }
}
