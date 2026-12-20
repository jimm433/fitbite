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

    /** 記錄用的名稱，例如「珍珠鮮奶茶（大杯・半糖・少冰）」。 */
    fun name(base: Base, sugar: Sugar, ice: Ice, size: Size, toppings: Set<Topping>): String {
        val prefix = Topping.entries.filter { it in toppings }.joinToString("") { it.label }
        return "$prefix${base.label}（${size.label}・${sugar.label}・${ice.label}）"
    }
}
