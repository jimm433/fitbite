package app.fitbite.core.domain

import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutritionTarget
import kotlin.math.roundToInt

/**
 * 報表的營養素與三餐分布：只算有記錄的日子的平均，跟目標比是「參考」，不打分數。
 * 提醒只往「吃夠」的方向（蛋白質不足、早餐常常沒吃），不提醒少吃。
 */
object NutritionReport {
    data class Macro(val label: String, val averageG: Int, val targetG: Int, val partial: Boolean = false) {
        /** 平均佔目標的百分比。 */
        val percent: Int get() = if (targetG <= 0) 0 else (averageG * 100.0 / targetG).roundToInt()
    }

    data class MealShare(val meal: MealType, val percent: Int, val averageKcal: Int)

    data class Summary(
        val loggedDays: Int,
        val macros: List<Macro>,
        val meals: List<MealShare>,
        /** 有記錄的日子裡，有記早餐的天數。 */
        val breakfastDays: Int,
        val tips: List<String>,
        /** 蛋白質／碳水／脂肪沒有填齊的筆數，平均會比實際少。 */
        val missingMacros: Int = 0,
    )

    fun of(entries: List<DiaryEntry>, fromDay: Long, toDay: Long, target: NutritionTarget, today: Long = Long.MIN_VALUE): Summary? {
        val all = entries.filter { it.epochDay in fromDay..toDay }
        // 今天還沒吃完，有其他日子可以算時先不算進平均。
        val finished = WeeklyReport.finishedDays(all.map { it.epochDay }, today)
        val inRange = all.filter { it.epochDay in finished }
        val days = inRange.map { it.epochDay }.distinct()
        if (days.isEmpty()) return null
        val n = days.size.toDouble()
        fun avg(sel: (DiaryEntry) -> Double?) = (inRange.sumOf { sel(it) ?: 0.0 } / n).roundToInt()
        val partial = DiaryMath.partialMacros(inRange)
        val macros = listOf(
            Macro("蛋白質", avg { it.proteinG }, target.proteinG, partial.protein),
            Macro("碳水化合物", avg { it.carbG }, target.carbG, partial.carb),
            Macro("脂肪", avg { it.fatG }, target.fatG, partial.fat),
        )
        val totalKcal = inRange.sumOf { it.kcal }
        val meals = MealType.entries.map { meal ->
            val kcal = inRange.filter { it.mealType == meal }.sumOf { it.kcal }
            MealShare(
                meal = meal,
                percent = if (totalKcal <= 0) 0 else (kcal * 100 / totalKcal).roundToInt(),
                averageKcal = (kcal / n).roundToInt(),
            )
        }
        val breakfastDays = inRange.filter { it.mealType == MealType.BREAKFAST }.map { it.epochDay }.distinct().size
        // 很多熱量不知道含多少蛋白質時，不能說吃得不夠。
        val unknownKcal = inRange.filter { it.proteinG == null }.sumOf { it.kcal }
        val proteinKnown = unknownKcal <= totalKcal * 0.1
        val tips = buildList {
            val protein = macros[0]
            if (days.size >= 3 && proteinKnown && protein.targetG > 0 && protein.percent < 80) {
                add("蛋白質平均只有目標的 ${protein.percent}%，每餐加一份豆魚蛋肉會更有飽足感")
            }
            if (days.size >= 3 && breakfastDays * 2 < days.size) {
                add("早餐常常沒記到，早上吃一點東西，下午比較不會餓過頭")
            }
        }
        return Summary(days.size, macros, meals, breakfastDays, tips, DiaryMath.missingMacros(inRange))
    }
}
