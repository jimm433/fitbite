package app.fitbite.core.domain

import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.Food
import app.fitbite.core.model.MealType
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 七日飲食計畫：依每日目標分配三餐，避開過敏原，同一道菜至少隔 3 天。
 * 早餐約 25%、午餐 40%、晚餐 35%。
 */
object WeekPlanner {
    enum class Style(val labelZh: String) {
        EAT_OUT("外食"),
        COOK("自己煮"),
        MIXED("平日外食、假日煮"),
    }

    /** 計畫裡的一餐。[recipe] 為 true 時 [name] 對得到 [Recipes]。 */
    data class Slot(
        val epochDay: Long,
        val meal: MealType,
        val name: String,
        val foodId: String?,
        val grams: Double?,
        val kcal: Int,
        val proteinG: Double?,
        val carbG: Double?,
        val fatG: Double?,
        val recipe: Boolean,
    )

    /** 現有計畫是哪一種排法，重新排時先選好同一種。 */
    fun styleOf(plan: List<Slot>): Style = when {
        plan.none { it.recipe } -> Style.EAT_OUT
        plan.all { it.recipe } -> Style.COOK
        else -> Style.MIXED
    }

    val meals = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)

    private fun share(meal: MealType) = when (meal) {
        MealType.BREAKFAST -> 0.25
        MealType.LUNCH -> 0.40
        else -> 0.35
    }

    private const val REPEAT_GAP_DAYS = 3
    private val BREAKFAST = setOf("早餐", "麵包")
    private val MAIN = setOf("飯類", "麵類", "便當", "日式", "韓式", "異國", "粥")

    private fun cooking(style: Style, epochDay: Long): Boolean = when (style) {
        Style.EAT_OUT -> false
        Style.COOK -> true
        // epochDay 0 是星期四；+3 之後對 7 取餘數，週一為 0。
        Style.MIXED -> Math.floorMod(epochDay + 3, 7L) >= 5
    }

    fun options(
        epochDay: Long,
        meal: MealType,
        style: Style,
        commons: List<Food>,
        prefs: DietPrefs,
    ): List<Slot> = if (cooking(style, epochDay)) {
        Recipes.all.filter { it.breakfast == (meal == MealType.BREAKFAST) && it.allowed(prefs) }
            .map { slotOf(epochDay, meal, it) }
    } else {
        val categories = if (meal == MealType.BREAKFAST) BREAKFAST else MAIN
        commons.filter { it.category in categories && it.servingG != null && DietCheck.allowed(it, prefs) }
            .map { slotOf(epochDay, meal, it) }
            // 單獨一片吐司、一碗白飯不算一餐。
            .filter { it.kcal >= 200 }
    }

    fun slotOf(epochDay: Long, meal: MealType, r: Recipe) = Slot(
        epochDay, meal, r.name, null, null, r.kcal, r.proteinG.toDouble(), r.carbG.toDouble(), r.fatG.toDouble(), true,
    )

    fun slotOf(epochDay: Long, meal: MealType, f: Food): Slot {
        val g = f.servingG ?: 100.0
        return Slot(
            epochDay, meal, f.nameZh, f.id, g, (f.kcalPer100g * g / 100).roundToInt(),
            f.proteinG?.times(g / 100), f.carbG?.times(g / 100), f.fatG?.times(g / 100), false,
        )
    }

    /**
     * 從 [startDay] 開始 [days] 天。[seed] 不同會排出不同的菜。
     * 找不到符合的菜時那一餐會空著，不會塞進有過敏原的東西。
     */
    fun plan(
        startDay: Long,
        targetKcal: Int,
        style: Style,
        commons: List<Food>,
        prefs: DietPrefs,
        seed: Int = 0,
        days: Int = 7,
    ): List<Slot> {
        val result = mutableListOf<Slot>()
        (0 until days).forEach { i ->
            val day = startDay + i
            meals.forEach { meal ->
                pick(options(day, meal, style, commons, prefs), result, day, (targetKcal * share(meal)).roundToInt(), seed)
                    ?.let { result += it }
            }
        }
        return result
    }

    /** 換一道：不要現在這道，也避開前後 3 天出現過的。 */
    fun swap(current: Slot, plan: List<Slot>, options: List<Slot>, targetKcal: Int, seed: Int): Slot? =
        pick(
            options.filter { it.name != current.name },
            plan.filterNot { it.epochDay == current.epochDay && it.meal == current.meal },
            current.epochDay,
            (targetKcal * share(current.meal)).roundToInt(),
            seed,
        )

    private fun pick(options: List<Slot>, used: List<Slot>, day: Long, budget: Int, seed: Int): Slot? {
        val recent = used.filter { abs(it.epochDay - day) <= REPEAT_GAP_DAYS }.map { it.name }.toSet()
        val fresh = options.filter { it.name !in recent }.ifEmpty { options }
        // 先看熱量合不合，再從最合的一批裡依日期和種子輪流挑。
        val close = fresh.filter { it.kcal in (budget * 0.75).roundToInt()..(budget * 1.1).roundToInt() }
            .ifEmpty { fresh.sortedBy { abs(it.kcal - budget) }.take(5) }
        return close.minByOrNull { mix(it.name.hashCode(), day, seed) }
    }

    private fun mix(hash: Int, day: Long, seed: Int): Int {
        var h = hash * 31 + day.toInt() * 1_000_003 + seed * 7_919
        h = h xor (h ushr 15)
        h *= -0x7a143589
        return (h xor (h ushr 13)) and Int.MAX_VALUE
    }
}
