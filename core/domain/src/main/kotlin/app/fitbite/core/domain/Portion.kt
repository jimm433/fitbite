package app.fitbite.core.domain

import app.fitbite.core.model.Food
import kotlin.math.abs
import kotlin.math.roundToInt

/** 份量：有一般份量的食物（1 碗、1 個…）用份數選，其他用公克。 */
object Portion {
    /** 快速選項：標籤與對應公克數。 */
    data class Option(val label: String, val grams: Double)

    private val GRAM_OPTIONS = listOf(50.0, 100.0, 150.0, 200.0, 300.0)
    private val SERVING_COUNTS = listOf(0.5, 1.0, 1.5, 2.0)
    private val PORTION_ONLY_COUNTS = SERVING_COUNTS + 3.0

    /** 第一次加這個食物時預設的公克數：有一般份量就是 1 份，否則 100 g。 */
    fun defaultGrams(food: Food): Double = food.servingG ?: 100.0

    fun options(food: Food): List<Option> {
        val serving = food.servingG
        val unit = food.servingUnit
        if (serving == null || unit.isNullOrBlank()) return GRAM_OPTIONS.map { Option("${it.roundToInt()} g", it) }
        // 沒有重量可以填的，多給一個選項。
        return (if (food.byPortion) PORTION_ONLY_COUNTS else SERVING_COUNTS).map { Option("${countLabel(it)} $unit", serving * it) }
    }

    /** 填進輸入框的公克數：最多一位小數，整數不帶小數點。 */
    fun input(grams: Double): String {
        val tenths = (grams * 10).roundToInt()
        return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
    }

    /** 輸入框裡的公克數是不是這個選項。 */
    fun matches(option: Option, grams: Double?): Boolean = grams != null && input(option.grams) == input(grams)

    /** 份數的寫法：0.5 → ½、1.5 → 1.5、2 → 2。 */
    fun countLabel(count: Double): String = when {
        abs(count - 0.5) < 1e-9 -> "½"
        abs(count - count.roundToInt()) < 1e-9 -> count.roundToInt().toString()
        else -> "%.1f".format(count)
    }

    /** 份量說明，例如「1 碗（200 g）」或「約 1.3 碗（260 g）」；沒有一般份量時只寫公克，不知道重量時只寫份數。 */
    fun describe(food: Food, grams: Double): String {
        val g = "${grams.roundToInt()} g"
        val serving = food.servingG ?: return g
        val unit = food.servingUnit?.takeIf { it.isNotBlank() } ?: return g
        val count = grams / serving
        val rounded = (count * 10).roundToInt() / 10.0
        val exact = SERVING_COUNTS.any { abs(it - count) < 1e-6 } || abs(count - count.roundToInt()) < 1e-6
        val prefix = if (exact) "" else "約 "
        val text = "$prefix${countLabel(if (exact) count else rounded)} $unit"
        return if (food.byPortion) text else "$text（$g）"
    }

    /** 一份的熱量（有一般份量才有）。 */
    fun kcalPerServing(food: Food): Int? = food.servingG?.let { (food.kcalPer100g * it / 100).roundToInt() }
}
