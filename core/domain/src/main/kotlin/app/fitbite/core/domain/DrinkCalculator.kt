package app.fitbite.core.domain

import kotlin.math.roundToInt

/**
 * 手搖飲熱量估算。數字是一般連鎖店的大略值（以大杯 700 ml、正常冰為基準），
 * 只用來抓個方向，畫面上要標示「估算」。
 */
object DrinkCalculator {

    enum class Base(val label: String, val kcal: Int) {
        TEA("純茶", 0),
        LEMON_TEA("檸檬茶", 35),
        FRUIT_TEA("水果茶", 90),
        YAKULT_GREEN("多多綠", 140),
        MILK_TEA("奶茶", 180),
        FRESH_MILK_TEA("鮮奶茶", 210),
    }

    /** 糖量比例；全糖大杯約 48 g 糖 ≈ 192 大卡。 */
    enum class Sugar(val label: String, val ratio: Double) {
        NONE("無糖", 0.0),
        LIGHT("微糖", 0.3),
        HALF("半糖", 0.5),
        LESS("少糖", 0.7),
        FULL("全糖", 1.0),
    }

    /** 冰塊越少，杯裡的飲料越多。 */
    enum class Ice(val label: String, val liquidFactor: Double) {
        NORMAL("正常冰", 1.0),
        LESS("少冰", 1.1),
        NONE("去冰", 1.2),
    }

    enum class Size(val label: String, val ml: Int) {
        MEDIUM("中杯", 500),
        LARGE("大杯", 700),
    }

    enum class Topping(val label: String, val kcal: Int) {
        PEARL("珍珠", 150),
        TARO_BALL("芋圓", 120),
        PUDDING("布丁", 100),
        CREAM_CAP("奶蓋", 120),
        COCONUT_JELLY("椰果", 50),
        GRASS_JELLY("仙草", 30),
        ALOE("蘆薈", 30),
    }

    const val FULL_SUGAR_KCAL_LARGE = 192

    /** 估算總熱量（大卡，取整數）。配料不隨杯量縮放。 */
    fun kcal(base: Base, sugar: Sugar, ice: Ice, size: Size, toppings: Set<Topping>): Int {
        val sizeFactor = size.ml / Size.LARGE.ml.toDouble()
        val liquid = (base.kcal + FULL_SUGAR_KCAL_LARGE * sugar.ratio) * sizeFactor * ice.liquidFactor
        return (liquid + toppings.sumOf { it.kcal }).roundToInt()
    }

    /**
     * 三大營養素估算，加總的熱量和 [kcal] 相同。純糖和茶湯算碳水；
     * 鮮奶茶用牛奶、奶茶用奶精的大略比例；配料多半是澱粉，只有布丁和奶蓋有蛋白質和脂肪。
     */
    fun macros(base: Base, sugar: Sugar, ice: Ice, size: Size, toppings: Set<Topping>): DiaryMath.Macros {
        val factor = size.ml / Size.LARGE.ml.toDouble() * ice.liquidFactor
        val parts = listOf(
            base.kcal * factor to baseShare(base),
            FULL_SUGAR_KCAL_LARGE * sugar.ratio * factor to CARB_ONLY,
        ) + toppings.map { it.kcal.toDouble() to toppingShare(it) }
        return DiaryMath.Macros(
            proteinG = parts.sumOf { (kcal, s) -> kcal * s.protein } / 4,
            carbG = parts.sumOf { (kcal, s) -> kcal * (1 - s.protein - s.fat) } / 4,
            fatG = parts.sumOf { (kcal, s) -> kcal * s.fat } / 9,
        )
    }

    /** 蛋白質和脂肪各佔多少熱量，剩下的是碳水。 */
    private data class Share(val protein: Double, val fat: Double)

    private val CARB_ONLY = Share(0.0, 0.0)

    private fun baseShare(base: Base): Share = when (base) {
        Base.MILK_TEA -> Share(0.04, 0.50)
        Base.FRESH_MILK_TEA -> Share(0.20, 0.50)
        else -> CARB_ONLY
    }

    private fun toppingShare(topping: Topping): Share = when (topping) {
        Topping.PUDDING -> Share(0.12, 0.28)
        Topping.CREAM_CAP -> Share(0.06, 0.74)
        else -> CARB_ONLY
    }

    /** 記錄用的名稱，例如「珍珠鮮奶茶（大杯・半糖・少冰）」。 */
    fun name(base: Base, sugar: Sugar, ice: Ice, size: Size, toppings: Set<Topping>): String {
        val prefix = Topping.entries.filter { it in toppings }.joinToString("") { it.label }
        return "$prefix${base.label}（${size.label}・${sugar.label}・${ice.label}）"
    }
}
