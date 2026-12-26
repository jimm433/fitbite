package app.fitbite.core.domain

import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import kotlin.math.roundToInt

/** 飲食花費：只算有填價錢的紀錄。 */
object Spending {
    data class Summary(
        val total: Int,
        /** 有記花費的日子平均。 */
        val averagePerDay: Int,
        val daysWithPrice: Int,
        val daysOverBudget: Int,
        val byMeal: List<Pair<MealType, Int>>,
    )

    fun ofDay(entries: List<DiaryEntry>): Int? = entries.mapNotNull { it.price }.takeIf { it.isNotEmpty() }?.sum()

    fun of(entries: List<DiaryEntry>, fromDay: Long, toDay: Long, dailyBudget: Int?): Summary? {
        val priced = entries.filter { it.epochDay in fromDay..toDay && it.price != null }
        if (priced.isEmpty()) return null
        val perDay = priced.groupBy { it.epochDay }.mapValues { (_, es) -> es.sumOf { it.price ?: 0 } }
        val total = perDay.values.sum()
        return Summary(
            total = total,
            averagePerDay = (total.toDouble() / perDay.size).roundToInt(),
            daysWithPrice = perDay.size,
            daysOverBudget = if (dailyBudget == null) 0 else perDay.values.count { it > dailyBudget },
            byMeal = MealType.entries.map { m -> m to priced.filter { it.mealType == m }.sumOf { it.price ?: 0 } }.filter { it.second > 0 },
        )
    }
}
